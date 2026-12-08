// PdfTextExtractor.java
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.zip.DataFormatException;
import java.util.zip.Inflater;

/**
 * Lightweight PDF text extractor (no external libraries, no java.util collections).
 *
 * How it works:
 *  1. Every "N G obj ... endobj" object is stored in plain parallel arrays (PdfDoc).
 *  2. The real page tree (/Root -> /Pages -> /Kids) is walked so pages come out in order.
 *  3. Each page's /Resources gives font-name -> font object (e.g. /F1 -> obj 178).
 *  4. EVERY font has its OWN ToUnicode CMap (code -> Unicode). The content stream is
 *     interpreted and the active font is switched whenever a "Tf" operator appears.
 *
 * The old version merged all fonts' CMaps into one table. PDFs exported from
 * LibreOffice / PowerPoint use small per-font codes (01, 02, 03 ...) that mean DIFFERENT
 * letters in every font, so the merged table produced garbled text.
 */
public class PdfTextExtractor {

    private static final int MAX_FORM_DEPTH = 4;
    private static final int MAX_TREE_DEPTH = 40;

    // =====================================================================
    //  PUBLIC API
    // =====================================================================
    public static String extractText(File pdfFile) throws IOException, EmptyMaterialException {
        if (pdfFile == null || !pdfFile.exists() || !pdfFile.isFile()) {
            throw new EmptyMaterialException("Selected PDF file does not exist.");
        }
        byte[] rawBytes;
        try (FileInputStream fis = new FileInputStream(pdfFile);
             ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            byte[] buf = new byte[8192];
            int read;
            while ((read = fis.read(buf)) != -1) {
                baos.write(buf, 0, read);
            }
            rawBytes = baos.toByteArray();
        }

        PdfDoc doc = new PdfDoc(rawBytes);
        if (doc.latin.contains("/Encrypt")) {
            throw new EmptyMaterialException(
                    "'" + pdfFile.getName() + "' is password-protected. Remove the password or paste your text notes instead.");
        }
        doc.parseObjects();

        StringBuilder out = new StringBuilder();
        int pages = extractFromPageTree(doc, out);
        if (pages == 0) {
            pages = extractFromAllPageObjects(doc, out);
        }

        String cleaned = cleanExtractedText(out.toString());
        if (cleaned.length() < PersistenceManager.MIN_NOTE_CHARS || !looksLikeReadableText(cleaned)) {
            throw new EmptyMaterialException(
                    "Could not extract clean readable text from '" + pdfFile.getName()
                    + "' (it may be scanned, image-based, or use custom font encoding). Paste your text notes instead.");
        }
        return cleaned;
    }

    // =====================================================================
    //  PDF OBJECT TABLE (plain arrays + counters)
    // =====================================================================
    private static class PdfDoc {
        final byte[] data;
        final String latin;          // same bytes viewed as ISO-8859-1 (1 char = 1 byte)
        int[] objNum = new int[512];
        String[] objDict = new String[512];
        int[] strStart = new int[512];   // -1 when the object has no stream
        int[] strEnd = new int[512];
        int count = 0;
        int[] indexByNum = new int[1024];   // object number -> position in the arrays (+1), 0 = none
        FontMap[] fontCache = new FontMap[1024];

        PdfDoc(byte[] data) {
            this.data = data;
            this.latin = new String(data, StandardCharsets.ISO_8859_1);
        }

        void addObject(int num, String dict, int sStart, int sEnd) {
            if (num < 0 || num > 5_000_000) {
                return;
            }
            if (num >= indexByNum.length) {
                int newLen = Math.max(num + 1, indexByNum.length * 2);
                int[] bigger = new int[newLen];
                System.arraycopy(indexByNum, 0, bigger, 0, indexByNum.length);
                indexByNum = bigger;
                FontMap[] biggerFonts = new FontMap[newLen];
                System.arraycopy(fontCache, 0, biggerFonts, 0, fontCache.length);
                fontCache = biggerFonts;
            }
            int existing = indexByNum[num] - 1;
            if (existing >= 0) {              // later definition wins (incremental update)
                objDict[existing] = dict;
                strStart[existing] = sStart;
                strEnd[existing] = sEnd;
                return;
            }
            if (count == objNum.length) {
                int newLen = count * 2;
                int[] n2 = new int[newLen];
                String[] d2 = new String[newLen];
                int[] s2 = new int[newLen];
                int[] e2 = new int[newLen];
                System.arraycopy(objNum, 0, n2, 0, count);
                System.arraycopy(objDict, 0, d2, 0, count);
                System.arraycopy(strStart, 0, s2, 0, count);
                System.arraycopy(strEnd, 0, e2, 0, count);
                objNum = n2;
                objDict = d2;
                strStart = s2;
                strEnd = e2;
            }
            objNum[count] = num;
            objDict[count] = dict;
            strStart[count] = sStart;
            strEnd[count] = sEnd;
            indexByNum[num] = count + 1;
            count++;
        }

        int indexOf(int num) {
            if (num < 0 || num >= indexByNum.length) {
                return -1;
            }
            return indexByNum[num] - 1;
        }

        String dictOf(int num) {
            int idx = indexOf(num);
            return idx < 0 ? null : objDict[idx];
        }

        // ---- find every "N G obj" in the file ----
        void parseObjects() {
            int len = latin.length();
            int pos = 0;
            while (pos < len) {
                int o = latin.indexOf("obj", pos);
                if (o < 0) {
                    break;
                }
                pos = o + 3;
                if (o < 4 || !isWs(latin.charAt(o - 1))) {
                    continue;                                  // skips "endobj"
                }
                if (o + 3 < len && Character.isLetter(latin.charAt(o + 3))) {
                    continue;                                  // skips "object"
                }
                int p = o - 1;
                while (p >= 0 && isWs(latin.charAt(p))) p--;
                int genEnd = p + 1;
                while (p >= 0 && Character.isDigit(latin.charAt(p))) p--;
                if (p + 1 == genEnd) continue;
                while (p >= 0 && isWs(latin.charAt(p))) p--;
                int numEnd = p + 1;
                while (p >= 0 && Character.isDigit(latin.charAt(p))) p--;
                int numStart = p + 1;
                if (numStart == numEnd || numEnd - numStart > 9) continue;
                int num = Integer.parseInt(latin.substring(numStart, numEnd));

                int bodyStart = o + 3;
                int endObj = latin.indexOf("endobj", bodyStart);
                int limit = (endObj == -1) ? len : endObj;
                int kw = findStreamKeyword(bodyStart, limit);
                if (kw >= 0) {
                    String dict = latin.substring(bodyStart, kw);
                    int contentStart = kw + 6;
                    if (contentStart < len && latin.charAt(contentStart) == '\r') contentStart++;
                    if (contentStart < len && latin.charAt(contentStart) == '\n') contentStart++;
                    int endStream = latin.indexOf("endstream", contentStart);
                    if (endStream == -1) {
                        endStream = limit;
                    }
                    int contentEnd = endStream;
                    if (contentEnd > contentStart && latin.charAt(contentEnd - 1) == '\n') contentEnd--;
                    if (contentEnd > contentStart && latin.charAt(contentEnd - 1) == '\r') contentEnd--;
                    addObject(num, dict, contentStart, Math.max(contentStart, contentEnd));
                    pos = Math.max(pos, endStream + 9);
                } else {
                    addObject(num, latin.substring(bodyStart, limit), -1, -1);
                    pos = Math.max(pos, limit + 6);
                }
            }
            expandObjectStreams();
        }

        private int findStreamKeyword(int from, int limit) {
            int idx = latin.indexOf("stream", from);
            while (idx != -1 && idx < limit) {
                boolean leftOk = idx == 0 || !Character.isLetter(latin.charAt(idx - 1));
                boolean rightOk = idx + 6 < latin.length()
                        && (latin.charAt(idx + 6) == '\n' || latin.charAt(idx + 6) == '\r');
                if (leftOk && rightOk) {
                    return idx;
                }
                idx = latin.indexOf("stream", idx + 6);
            }
            return -1;
        }

        // ---- PDF 1.5+ may hide objects inside compressed /ObjStm streams ----
        private void expandObjectStreams() {
            int snapshot = count;
            for (int i = 0; i < snapshot; i++) {
                String d = objDict[i];
                if (d == null || strStart[i] < 0 || !hasNameValue(d, "/Type", "/ObjStm")) {
                    continue;
                }
                byte[] bytes = streamBytes(objNum[i]);
                if (bytes == null) continue;
                String body = new String(bytes, StandardCharsets.ISO_8859_1);
                int n = intAfterKey(d, "/N");
                int first = intAfterKey(d, "/First");
                if (n <= 0 || first < 0) continue;
                int[] nums = new int[n];
                int[] offs = new int[n];
                int p = 0;
                int found = 0;
                for (int k = 0; k < n; k++) {
                    p = skipWs(body, p);
                    int e1 = p;
                    while (e1 < body.length() && Character.isDigit(body.charAt(e1))) e1++;
                    if (e1 == p) break;
                    int num = Integer.parseInt(body.substring(p, e1));
                    p = skipWs(body, e1);
                    int e2 = p;
                    while (e2 < body.length() && Character.isDigit(body.charAt(e2))) e2++;
                    if (e2 == p) break;
                    nums[k] = num;
                    offs[k] = Integer.parseInt(body.substring(p, e2));
                    p = e2;
                    found++;
                }
                for (int k = 0; k < found; k++) {
                    int s = first + offs[k];
                    int e = (k + 1 < found) ? first + offs[k + 1] : body.length();
                    if (s >= 0 && s <= e && e <= body.length() && indexOf(nums[k]) < 0) {
                        addObject(nums[k], body.substring(s, e), -1, -1);
                    }
                }
            }
        }

        // ---- decoded bytes of an object's stream (null if unsupported filter / no stream) ----
        byte[] streamBytes(int num) {
            int idx = indexOf(num);
            if (idx < 0 || strStart[idx] < 0) {
                return null;
            }
            int len = strEnd[idx] - strStart[idx];
            if (len <= 0) {
                return new byte[0];
            }
            byte[] raw = new byte[len];
            System.arraycopy(data, strStart[idx], raw, 0, len);
            String dict = objDict[idx];
            if (findKey(dict, "/Filter") < 0) {
                return raw;
            }
            if (dict.contains("/FlateDecode") || dict.contains("/Fl ") || dict.contains("/Fl]")) {
                return tryInflate(raw);
            }
            return null;
        }

        // ---- fonts: one CMap per font object ----
        FontMap getFont(int fontObj) {
            int idx = indexOf(fontObj);
            if (idx < 0) {
                return null;
            }
            if (fontCache[fontObj] != null) {
                return fontCache[fontObj];
            }
            FontMap fm = new FontMap();
            String d = objDict[idx];
            boolean type0 = d.contains("/Type0");
            if (type0) {
                fm.codeBytes = 2;
            }
            fm.winAnsiFallback = !type0 && (d.contains("/WinAnsiEncoding") || d.contains("/MacRomanEncoding"));
            int tu = refAfterKey(this, d, "/ToUnicode");
            if (tu >= 0) {
                byte[] cm = streamBytes(tu);
                if (cm != null) {
                    parseCMap(new String(cm, StandardCharsets.ISO_8859_1), fm);
                }
            }
            fontCache[fontObj] = fm;
            return fm;
        }
    }

    // =====================================================================
    //  ONE FONT'S CODE -> UNICODE TABLE
    // =====================================================================
    private static class FontMap {
        String[] vals = new String[256];
        boolean hasMap = false;
        boolean winAnsiFallback = false;
        int codeBytes = 1;

        void put(int code, String v) {
            if (code < 0 || code > 65535 || v == null || v.isEmpty()) {
                return;
            }
            if (code >= vals.length) {
                int newLen = Math.min(65536, Math.max(code + 1, vals.length * 2));
                String[] bigger = new String[newLen];
                System.arraycopy(vals, 0, bigger, 0, vals.length);
                vals = bigger;
            }
            vals[code] = v;
            hasMap = true;
        }

        String get(int code) {
            return (code >= 0 && code < vals.length) ? vals[code] : null;
        }
    }

    private static void parseCMap(String cmap, FontMap fm) {
        int cs = cmap.indexOf("begincodespacerange");
        if (cs >= 0) {
            int o = cmap.indexOf('<', cs);
            int c = (o >= 0) ? cmap.indexOf('>', o) : -1;
            if (o >= 0 && c > o) {
                int digits = cmap.substring(o + 1, c).replaceAll("\\s+", "").length();
                fm.codeBytes = Math.max(1, Math.min(2, digits / 2));
            }
        }
        int pos = 0;
        while (pos < cmap.length()) {
            int a = cmap.indexOf("beginbfchar", pos);
            int b = cmap.indexOf("beginbfrange", pos);
            if (a == -1 && b == -1) {
                break;
            }
            if (a != -1 && (b == -1 || a < b)) {
                int end = cmap.indexOf("endbfchar", a);
                if (end == -1) break;
                parseBfChar(cmap.substring(a + 11, end), fm);
                pos = end + 9;
            } else {
                int end = cmap.indexOf("endbfrange", b);
                if (end == -1) break;
                parseBfRange(cmap.substring(b + 12, end), fm);
                pos = end + 10;
            }
        }
    }

    private static void parseBfChar(String sec, FontMap fm) {
        int i = 0;
        while (i < sec.length()) {
            int o1 = sec.indexOf('<', i);
            if (o1 == -1) break;
            int c1 = sec.indexOf('>', o1 + 1);
            if (c1 == -1) break;
            int o2 = sec.indexOf('<', c1 + 1);
            if (o2 == -1) break;
            int c2 = sec.indexOf('>', o2 + 1);
            if (c2 == -1) break;
            int src = hexToInt(sec.substring(o1 + 1, c1));
            String dst = hexToUtf16(sec.substring(o2 + 1, c2));
            if (src >= 0) {
                fm.put(src, dst);
            }
            i = c2 + 1;
        }
    }

    private static void parseBfRange(String sec, FontMap fm) {
        int i = 0;
        while (i < sec.length()) {
            int o1 = sec.indexOf('<', i);
            if (o1 == -1) break;
            int c1 = sec.indexOf('>', o1 + 1);
            if (c1 == -1) break;
            int o2 = sec.indexOf('<', c1 + 1);
            if (o2 == -1) break;
            int c2 = sec.indexOf('>', o2 + 1);
            if (c2 == -1) break;
            int lo = hexToInt(sec.substring(o1 + 1, c1));
            int hi = hexToInt(sec.substring(o2 + 1, c2));
            int p = skipWs(sec, c2 + 1);
            if (p < sec.length() && sec.charAt(p) == '<') {
                int c3 = sec.indexOf('>', p + 1);
                if (c3 == -1) break;
                String base = hexToUtf16(sec.substring(p + 1, c3));
                if (lo >= 0 && hi >= lo && !base.isEmpty()) {
                    int span = Math.min(hi - lo, 65535);
                    String head = base.substring(0, base.length() - 1);
                    char last = base.charAt(base.length() - 1);
                    for (int k = 0; k <= span; k++) {
                        fm.put(lo + k, head + (char) (last + k));
                    }
                }
                i = c3 + 1;
            } else if (p < sec.length() && sec.charAt(p) == '[') {
                int close = sec.indexOf(']', p + 1);
                if (close == -1) break;
                int q = p + 1;
                int code = lo;
                while (q < close && code <= hi) {
                    int ho = sec.indexOf('<', q);
                    if (ho == -1 || ho > close) break;
                    int hc = sec.indexOf('>', ho + 1);
                    if (hc == -1) break;
                    fm.put(code, hexToUtf16(sec.substring(ho + 1, hc)));
                    code++;
                    q = hc + 1;
                }
                i = close + 1;
            } else {
                i = c2 + 1;
            }
        }
    }

    private static int hexToInt(String hex) {
        String clean = hex.replaceAll("\\s+", "");
        if (clean.isEmpty() || clean.length() > 8) {
            return -1;
        }
        try {
            return Integer.parseInt(clean, 16);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private static String hexToUtf16(String hex) {
        String clean = hex.replaceAll("\\s+", "");
        StringBuilder sb = new StringBuilder();
        try {
            if (clean.length() == 2) {
                sb.append((char) Integer.parseInt(clean, 16));
            } else {
                for (int i = 0; i + 3 < clean.length(); i += 4) {
                    sb.append((char) Integer.parseInt(clean.substring(i, i + 4), 16));
                }
            }
        } catch (NumberFormatException ignored) {
            // leave whatever was decoded so far
        }
        return sb.toString();
    }

    // =====================================================================
    //  PAGE TREE
    // =====================================================================
    private static int extractFromPageTree(PdfDoc doc, StringBuilder out) {
        int root = -1;
        int r = doc.latin.lastIndexOf("/Root");
        if (r >= 0) {
            int[] ref = new int[2];
            if (readRefAt(doc.latin, skipWs(doc.latin, r + 5), ref)) {
                root = ref[0];
            }
        }
        if (root < 0) {
            return 0;
        }
        String catalog = doc.dictOf(root);
        if (catalog == null) {
            return 0;
        }
        int pagesRef = refAfterKey(doc, catalog, "/Pages");
        if (pagesRef < 0) {
            return 0;
        }
        return walkPages(doc, pagesRef, null, out, 0);
    }

    private static int walkPages(PdfDoc doc, int num, String inheritedRes, StringBuilder out, int depth) {
        if (depth > MAX_TREE_DEPTH) {
            return 0;
        }
        String d = doc.dictOf(num);
        if (d == null) {
            return 0;
        }
        String own = dictValue(doc, d, "/Resources");
        String res = (own != null) ? own : inheritedRes;
        int kids = findKey(d, "/Kids");
        if (kids >= 0 && !hasNameValue(d, "/Type", "/Page")) {
            int open = d.indexOf('[', kids);
            if (open < 0) {
                return 0;
            }
            int close = d.indexOf(']', open);
            if (close < 0) {
                close = d.length();
            }
            int total = 0;
            int p = open + 1;
            int[] ref = new int[2];
            while (p < close) {
                p = skipWs(d, p);
                if (p >= close) break;
                if (readRefAt(d, p, ref)) {
                    total += walkPages(doc, ref[0], res, out, depth + 1);
                    p = ref[1];
                } else {
                    p++;
                }
            }
            return total;
        }
        processPage(doc, d, res, out);
        return 1;
    }

    private static int extractFromAllPageObjects(PdfDoc doc, StringBuilder out) {
        int pages = 0;
        for (int i = 0; i < doc.count; i++) {
            String d = doc.objDict[i];
            if (d != null && hasNameValue(d, "/Type", "/Page")) {
                processPage(doc, d, dictValue(doc, d, "/Resources"), out);
                pages++;
            }
        }
        return pages;
    }

    private static void processPage(PdfDoc doc, String pageDict, String resDict, StringBuilder out) {
        StringBuilder content = new StringBuilder();
        int k = findKey(pageDict, "/Contents");
        if (k >= 0) {
            int p = skipWs(pageDict, k + 9);
            int[] ref = new int[2];
            if (p < pageDict.length() && pageDict.charAt(p) == '[') {
                int close = pageDict.indexOf(']', p);
                if (close < 0) close = pageDict.length();
                p++;
                while (p < close) {
                    p = skipWs(pageDict, p);
                    if (p >= close) break;
                    if (readRefAt(pageDict, p, ref)) {
                        appendStream(doc, ref[0], content);
                        p = ref[1];
                    } else {
                        p++;
                    }
                }
            } else if (readRefAt(pageDict, p, ref)) {
                appendStream(doc, ref[0], content);
            }
        }
        if (content.length() > 0) {
            Interp in = new Interp(doc, out);
            in.run(content.toString(), buildResources(doc, resDict), 0);
        }
        out.append("\n\n");
    }

    private static void appendStream(PdfDoc doc, int num, StringBuilder content) {
        byte[] b = doc.streamBytes(num);
        if (b != null && b.length > 0) {
            content.append(new String(b, StandardCharsets.ISO_8859_1)).append('\n');
        }
    }

    // =====================================================================
    //  PAGE / FORM RESOURCES  (/F1 -> font object, /Fm1 -> form object)
    // =====================================================================
    private static class Resources {
        String[] fNames = new String[16];
        int[] fObjs = new int[16];
        int fCount = 0;
        String[] xNames = new String[16];
        int[] xObjs = new int[16];
        int xCount = 0;

        void addFont(String name, int obj) {
            if (fCount == fNames.length) {
                String[] n2 = new String[fCount * 2];
                int[] o2 = new int[fCount * 2];
                System.arraycopy(fNames, 0, n2, 0, fCount);
                System.arraycopy(fObjs, 0, o2, 0, fCount);
                fNames = n2;
                fObjs = o2;
            }
            fNames[fCount] = name;
            fObjs[fCount] = obj;
            fCount++;
        }

        void addXObject(String name, int obj) {
            if (xCount == xNames.length) {
                String[] n2 = new String[xCount * 2];
                int[] o2 = new int[xCount * 2];
                System.arraycopy(xNames, 0, n2, 0, xCount);
                System.arraycopy(xObjs, 0, o2, 0, xCount);
                xNames = n2;
                xObjs = o2;
            }
            xNames[xCount] = name;
            xObjs[xCount] = obj;
            xCount++;
        }

        int findFont(String name) {
            for (int i = 0; i < fCount; i++) {
                if (fNames[i].equals(name)) return fObjs[i];
            }
            return -1;
        }

        int findXObject(String name) {
            for (int i = 0; i < xCount; i++) {
                if (xNames[i].equals(name)) return xObjs[i];
            }
            return -1;
        }
    }

    private static Resources buildResources(PdfDoc doc, String resDict) {
        Resources r = new Resources();
        if (resDict == null) {
            return r;
        }
        readNameRefs(dictValue(doc, resDict, "/Font"), r, true);
        readNameRefs(dictValue(doc, resDict, "/XObject"), r, false);
        return r;
    }

    private static void readNameRefs(String dict, Resources r, boolean fonts) {
        if (dict == null) {
            return;
        }
        int i = dict.indexOf("<<");
        i = (i < 0) ? 0 : i + 2;
        int[] ref = new int[2];
        while (i < dict.length()) {
            int slash = dict.indexOf('/', i);
            if (slash < 0) break;
            int e = slash + 1;
            while (e < dict.length() && !isDelimOrWs(dict.charAt(e))) e++;
            String name = dict.substring(slash + 1, e);
            int p = skipWs(dict, e);
            if (readRefAt(dict, p, ref)) {
                if (fonts) r.addFont(name, ref[0]);
                else r.addXObject(name, ref[0]);
                i = ref[1];
            } else if (dict.startsWith("<<", p)) {
                i = p + balanced(dict, p).length();
            } else {
                i = Math.max(e, p);
                if (i == e) i = e + 1;
            }
        }
    }

    // =====================================================================
    //  CONTENT-STREAM INTERPRETER
    // =====================================================================
    private static class Interp {
        final PdfDoc doc;
        final StringBuilder out;
        Resources res;
        FontMap cur = null;
        double fontSize = 10;

        double[] nums = new double[8];
        int numCount = 0;
        String lastName = null;
        String lastStr = null;
        String lastArr = null;

        // text position tracking (to decide "same line" vs "new line")
        double lineY = 0;           // Y of the current text line inside the BT block
        double ctmY = 0;            // translation of the current transformation matrix
        double ctmD = 1;            // vertical scale of the CTM
        double[] ctmYStack = new double[64];
        double[] ctmDStack = new double[64];
        int stackTop = 0;
        boolean needBreakCheck = false;
        boolean haveEmit = false;
        double lastEmitY = 0;

        Interp(PdfDoc doc, StringBuilder out) {
            this.doc = doc;
            this.out = out;
        }

        void run(String s, Resources resources, int depth) {
            Resources savedRes = this.res;
            this.res = resources;
            int n = s.length();
            int i = 0;
            boolean inArr = false;
            StringBuilder arr = null;
            numCount = 0;

            while (i < n) {
                char c = s.charAt(i);
                if (isWs(c)) {
                    i++;
                } else if (c == '%') {
                    while (i < n && s.charAt(i) != '\n' && s.charAt(i) != '\r') i++;
                } else if (c == '/') {
                    int j = i + 1;
                    while (j < n && !isDelimOrWs(s.charAt(j))) j++;
                    lastName = s.substring(i + 1, j);
                    i = j;
                } else if (c == '(') {
                    int[] next = new int[1];
                    String str = readLiteral(s, i, next);
                    i = next[0];
                    if (inArr) arr.append(decode(cur, str));
                    else lastStr = str;
                } else if (c == '<') {
                    if (i + 1 < n && s.charAt(i + 1) == '<') {
                        i += 2;
                    } else {
                        int close = s.indexOf('>', i + 1);
                        if (close < 0) break;
                        String str = hexToRaw(s.substring(i + 1, close));
                        i = close + 1;
                        if (inArr) arr.append(decode(cur, str));
                        else lastStr = str;
                    }
                } else if (c == '[') {
                    inArr = true;
                    arr = new StringBuilder();
                    i++;
                } else if (c == ']') {
                    inArr = false;
                    lastArr = (arr == null) ? "" : arr.toString();
                    i++;
                } else if (c == '>' || c == ')' || c == '{' || c == '}') {
                    i++;
                } else if (c == '+' || c == '-' || c == '.' || (c >= '0' && c <= '9')) {
                    int j = i + 1;
                    while (j < n && ((s.charAt(j) >= '0' && s.charAt(j) <= '9') || s.charAt(j) == '.'
                            || s.charAt(j) == '-')) j++;
                    double v = parseNumber(s.substring(i, j));
                    i = j;
                    if (inArr) {
                        // kerning inside a TJ array: big negative = visual gap = a space
                        if (v < -180 && arr.length() > 0 && arr.charAt(arr.length() - 1) != ' ') {
                            arr.append(' ');
                        }
                    } else {
                        if (numCount == nums.length) {
                            System.arraycopy(nums, 1, nums, 0, nums.length - 1);
                            numCount--;
                        }
                        nums[numCount++] = v;
                    }
                } else {
                    int j = i;
                    while (j < n && !isDelimOrWs(s.charAt(j))) j++;
                    if (j == i) j = i + 1;
                    String op = s.substring(i, j);
                    i = j;
                    if (op.equals("BI")) {
                        i = skipInlineImage(s, i);
                    } else {
                        handleOperator(op, depth);
                    }
                    numCount = 0;
                    lastName = null;
                    lastStr = null;
                    lastArr = null;
                }
            }
            this.res = savedRes;
        }

        private void handleOperator(String op, int depth) {
            switch (op) {
                case "q":
                    if (stackTop < ctmYStack.length) {
                        ctmYStack[stackTop] = ctmY;
                        ctmDStack[stackTop] = ctmD;
                        stackTop++;
                    }
                    break;
                case "Q":
                    if (stackTop > 0) {
                        stackTop--;
                        ctmY = ctmYStack[stackTop];
                        ctmD = ctmDStack[stackTop];
                    }
                    break;
                case "cm":
                    if (numCount >= 6) {
                        double d = nums[numCount - 3];
                        double f = nums[numCount - 1];
                        ctmY = ctmY + ctmD * f;
                        ctmD = ctmD * (d == 0 ? 1 : d);
                    }
                    break;
                case "BT":
                    lineY = 0;
                    break;
                case "Tf":
                    if (lastName != null && res != null) {
                        int fo = res.findFont(lastName);
                        cur = (fo >= 0) ? doc.getFont(fo) : null;
                    }
                    if (numCount >= 1 && nums[numCount - 1] != 0) {
                        fontSize = Math.abs(nums[numCount - 1]);
                    }
                    break;
                case "Td":
                case "TD":
                    if (numCount >= 2) {
                        lineY += nums[numCount - 1];
                    }
                    needBreakCheck = true;
                    break;
                case "Tm":
                    if (numCount >= 6) {
                        lineY = nums[numCount - 1];
                    }
                    needBreakCheck = true;
                    break;
                case "T*":
                    lineY -= fontSize * 1.2;
                    needBreakCheck = true;
                    break;
                case "Tj":
                    if (lastStr != null) emit(decode(cur, lastStr));
                    break;
                case "TJ":
                    if (lastArr != null) emit(lastArr);
                    break;
                case "'":
                case "\"":
                    lineY -= fontSize * 1.2;
                    needBreakCheck = true;
                    if (lastStr != null) emit(decode(cur, lastStr));
                    break;
                case "Do":
                    if (depth < MAX_FORM_DEPTH && lastName != null && res != null) {
                        doForm(res.findXObject(lastName), depth);
                    }
                    break;
                default:
                    break;
            }
        }

        private void doForm(int xobj, int depth) {
            if (xobj < 0) {
                return;
            }
            String d = doc.dictOf(xobj);
            if (d == null || !hasNameValue(d, "/Subtype", "/Form")) {
                return;
            }
            byte[] b = doc.streamBytes(xobj);
            if (b == null || b.length == 0) {
                return;
            }
            String own = dictValue(doc, d, "/Resources");
            Resources formRes = (own != null) ? buildResources(doc, own) : this.res;
            FontMap savedFont = cur;
            double savedSize = fontSize;
            run(new String(b, StandardCharsets.ISO_8859_1), formRes, depth + 1);
            cur = savedFont;
            fontSize = savedSize;
        }

        /** Append text, inserting a newline or space first if the text moved since the last piece. */
        private void emit(String text) {
            if (text == null || text.isEmpty()) {
                return;
            }
            if (needBreakCheck && !text.trim().isEmpty()) {
                double absY = ctmY + ctmD * lineY;
                if (haveEmit) {
                    double threshold = Math.max(1.0, fontSize * 0.6 * Math.abs(ctmD));
                    if (Math.abs(absY - lastEmitY) > threshold) {
                        ensureNewline();
                    } else if (!glueToPrevious(text)) {
                        ensureSpace();
                    }
                }
                lastEmitY = absY;
                haveEmit = true;
                needBreakCheck = false;
            }
            out.append(text);
        }

        /** True when no space belongs between the previous fragment and this one, e.g. "(" + "a" or "a" + ",". */
        private boolean glueToPrevious(String next) {
            int len = out.length();
            char prev = (len > 0) ? out.charAt(len - 1) : ' ';
            char first = next.charAt(0);
            return prev == '(' || prev == '[' || prev == '{'
                    || first == ',' || first == '.' || first == ';' || first == ':'
                    || first == ')' || first == ']' || first == '}';
        }

        private void ensureNewline() {
            int len = out.length();
            if (len > 0 && out.charAt(len - 1) != '\n') {
                out.append('\n');
            }
        }

        private void ensureSpace() {
            int len = out.length();
            if (len > 0 && out.charAt(len - 1) != ' ' && out.charAt(len - 1) != '\n') {
                out.append(' ');
            }
        }
    }

    // =====================================================================
    //  STRING DECODING THROUGH THE ACTIVE FONT
    // =====================================================================
    private static String decode(FontMap f, String raw) {
        StringBuilder sb = new StringBuilder();
        int len = raw.length();
        if (f == null || !f.hasMap) {
            if (f != null && f.codeBytes == 2) {
                return "";                           // composite font without ToUnicode: unreadable
            }
            for (int i = 0; i < len; i++) {
                char m = mapByteToChar(raw.charAt(i));
                if (m >= 32) sb.append(m);
            }
            return sb.toString();
        }
        int i = 0;
        while (i < len) {
            int code;
            if (f.codeBytes == 2 && i + 1 < len) {
                code = ((raw.charAt(i) & 0xFF) << 8) | (raw.charAt(i + 1) & 0xFF);
                i += 2;
            } else {
                code = raw.charAt(i) & 0xFF;
                i++;
            }
            String v = f.get(code);
            if (v != null) {
                sb.append(v);
            } else if (f.winAnsiFallback && code >= 32) {
                sb.append(mapByteToChar((char) code));
            }
        }
        return sb.toString();
    }

    private static char mapByteToChar(char c) {
        switch (c) {
            case 0x91: case 0x92: return '\'';
            case 0x93: case 0x94: return '"';
            case 0x96: case 0x97: return '-';
            case 0x95: return '\u2022';
            default: return (char) (c & 0xFF);
        }
    }

    private static String readLiteral(String s, int open, int[] next) {
        StringBuilder sb = new StringBuilder();
        int depth = 1;
        int n = s.length();
        int i = open + 1;
        while (i < n && depth > 0) {
            char c = s.charAt(i);
            if (c == '\\' && i + 1 < n) {
                char e = s.charAt(i + 1);
                if (e >= '0' && e <= '7') {
                    int v = 0;
                    int k = i + 1;
                    int digits = 0;
                    while (k < n && digits < 3 && s.charAt(k) >= '0' && s.charAt(k) <= '7') {
                        v = v * 8 + (s.charAt(k) - '0');
                        k++;
                        digits++;
                    }
                    sb.append((char) (v & 0xFF));
                    i = k;
                } else if (e == '\r') {
                    i += (i + 2 < n && s.charAt(i + 2) == '\n') ? 3 : 2;
                } else if (e == '\n') {
                    i += 2;
                } else {
                    switch (e) {
                        case 'n': sb.append('\n'); break;
                        case 'r': sb.append('\r'); break;
                        case 't': sb.append('\t'); break;
                        case 'b': sb.append('\b'); break;
                        case 'f': sb.append('\f'); break;
                        default: sb.append(e); break;      // \( \) \\ and unknown escapes
                    }
                    i += 2;
                }
                continue;
            }
            if (c == '(') {
                depth++;
                sb.append(c);
            } else if (c == ')') {
                depth--;
                if (depth > 0) sb.append(c);
            } else {
                sb.append(c);
            }
            i++;
        }
        next[0] = i;
        return sb.toString();
    }

    private static String hexToRaw(String hex) {
        String clean = hex.replaceAll("\\s+", "");
        if ((clean.length() & 1) == 1) {
            clean = clean + "0";
        }
        StringBuilder sb = new StringBuilder(clean.length() / 2);
        for (int i = 0; i + 1 < clean.length(); i += 2) {
            try {
                sb.append((char) Integer.parseInt(clean.substring(i, i + 2), 16));
            } catch (NumberFormatException ignored) {
                // skip bad byte
            }
        }
        return sb.toString();
    }

    private static int skipInlineImage(String s, int from) {
        int id = s.indexOf("ID", from);
        if (id < 0) {
            return s.length();
        }
        int p = id + 2;
        while (true) {
            int ei = s.indexOf("EI", p);
            if (ei < 0) {
                return s.length();
            }
            boolean leftOk = ei == 0 || isWs(s.charAt(ei - 1));
            boolean rightOk = ei + 2 >= s.length() || isWs(s.charAt(ei + 2));
            if (leftOk && rightOk) {
                return ei + 2;
            }
            p = ei + 2;
        }
    }

    private static double parseNumber(String t) {
        try {
            return Double.parseDouble(t);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    // =====================================================================
    //  SMALL PDF-DICTIONARY HELPERS
    // =====================================================================
    private static boolean isWs(char c) {
        return c == ' ' || c == '\n' || c == '\r' || c == '\t' || c == '\f' || c == 0;
    }

    private static boolean isDelimOrWs(char c) {
        return isWs(c) || c == '(' || c == ')' || c == '<' || c == '>' || c == '['
                || c == ']' || c == '{' || c == '}' || c == '/' || c == '%';
    }

    private static int skipWs(String s, int i) {
        while (i < s.length() && isWs(s.charAt(i))) i++;
        return i;
    }

    /** Finds "/Key" only when it is a complete name (so /Font does not match /FontDescriptor). */
    private static int findKey(String d, String key) {
        int from = 0;
        while (true) {
            int i = d.indexOf(key, from);
            if (i < 0) return -1;
            int e = i + key.length();
            if (e >= d.length() || !(Character.isLetterOrDigit(d.charAt(e)) || d.charAt(e) == '_'
                    || d.charAt(e) == '-' || d.charAt(e) == '.')) {
                return i;
            }
            from = i + 1;
        }
    }

    private static boolean hasNameValue(String d, String key, String value) {
        int k = findKey(d, key);
        if (k < 0) return false;
        int p = skipWs(d, k + key.length());
        if (!d.startsWith(value, p)) return false;
        int e = p + value.length();
        return e >= d.length() || !(Character.isLetterOrDigit(d.charAt(e)) || d.charAt(e) == '_');
    }

    private static int intAfterKey(String d, String key) {
        int k = findKey(d, key);
        if (k < 0) return -1;
        int p = skipWs(d, k + key.length());
        int e = p;
        while (e < d.length() && Character.isDigit(d.charAt(e))) e++;
        if (e == p || e - p > 9) return -1;
        return Integer.parseInt(d.substring(p, e));
    }

    /** Reads "N G R" at position p. On success fills out[0]=N, out[1]=index after the R. */
    private static boolean readRefAt(String s, int p, int[] out) {
        int n = s.length();
        int a = p;
        while (a < n && Character.isDigit(s.charAt(a))) a++;
        if (a == p || a - p > 9) return false;
        int num = Integer.parseInt(s.substring(p, a));
        int b = skipWs(s, a);
        if (b == a) return false;
        int c = b;
        while (c < n && Character.isDigit(s.charAt(c))) c++;
        if (c == b) return false;
        int d = skipWs(s, c);
        if (d == c || d >= n || s.charAt(d) != 'R') return false;
        out[0] = num;
        out[1] = d + 1;
        return true;
    }

    private static int refAfterKey(PdfDoc doc, String d, String key) {
        int k = findKey(d, key);
        if (k < 0) return -1;
        int[] ref = new int[2];
        return readRefAt(d, skipWs(d, k + key.length()), ref) ? ref[0] : -1;
    }

    /** Returns the "<< ... >>" text for a key, whether it is inline or an indirect reference. */
    private static String dictValue(PdfDoc doc, String d, String key) {
        int k = findKey(d, key);
        if (k < 0) return null;
        int p = skipWs(d, k + key.length());
        if (d.startsWith("<<", p)) {
            return balanced(d, p);
        }
        int[] ref = new int[2];
        if (readRefAt(d, p, ref)) {
            String t = doc.dictOf(ref[0]);
            if (t == null) return null;
            int q = t.indexOf("<<");
            return (q < 0) ? null : balanced(t, q);
        }
        return null;
    }

    private static String balanced(String s, int start) {
        int depth = 0;
        int i = start;
        while (i < s.length() - 1) {
            if (s.charAt(i) == '<' && s.charAt(i + 1) == '<') {
                depth++;
                i += 2;
            } else if (s.charAt(i) == '>' && s.charAt(i + 1) == '>') {
                depth--;
                i += 2;
                if (depth == 0) {
                    return s.substring(start, i);
                }
            } else {
                i++;
            }
        }
        return s.substring(start);
    }

    // =====================================================================
    //  CLEAN-UP AND SANITY CHECK
    // =====================================================================
    private static String cleanExtractedText(String raw) {
        StringBuilder sb = new StringBuilder(raw.length());
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            if (c == '\u00A0' || c == '\u2002' || c == '\u2003' || c == '\u2009' || c == '\u200B') {
                sb.append(' ');
            } else if (c == '\uFB01') {
                sb.append("fi");
            } else if (c == '\uFB02') {
                sb.append("fl");
            } else if (c == '\uFB00') {
                sb.append("ff");
            } else if (c >= '\uE000' && c <= '\uF8FF') {
                if (c == '\uF0B7' || c == '\uF0A7' || c == '\uF076') {
                    sb.append('\u2022');             // symbol-font bullets
                }                                    // any other private-use glyph is dropped
            } else if (c == '\uFFFD') {
                // drop replacement characters
            } else if (c < 32 && c != '\n' && c != '\t') {
                // drop control characters
            } else {
                sb.append(c);
            }
        }
        return sb.toString()
                .replaceAll("[ \\t]+", " ")
                .replaceAll(" ?\\n ?", "\n")
                .replaceAll("(?m)^\\d{1,4} / \\d{1,4}$", "")      // slide counters like "12 / 45"
                .replaceAll("\\n{3,}", "\n\n")
                .trim();
    }

    private static boolean looksLikeReadableText(String text) {
        if (text == null || text.trim().isEmpty()) {
            return false;
        }
        int letters = 0;
        int nonSpace = 0;
        int bad = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (Character.isWhitespace(c)) {
                continue;
            }
            nonSpace++;
            if (Character.isLetter(c)) {
                letters++;
            } else if (Character.isISOControl(c) || c == '\uFFFD' || (c >= '\uE000' && c <= '\uF8FF')) {
                bad++;
            }
        }
        if (nonSpace == 0 || letters < 10) {
            return false;
        }
        return ((double) letters / nonSpace) >= 0.30 && ((double) bad / nonSpace) <= 0.05;
    }

    // =====================================================================
    //  FLATE (ZLIB) DECOMPRESSION
    // =====================================================================
    private static byte[] tryInflate(byte[] compressed) {
        byte[] result = inflateWithMode(compressed, false);
        if (result != null && result.length > 0) {
            return result;
        }
        return inflateWithMode(compressed, true);
    }

    private static byte[] inflateWithMode(byte[] compressed, boolean nowrap) {
        Inflater inflater = new Inflater(nowrap);
        inflater.setInput(compressed);
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        try {
            byte[] buffer = new byte[8192];
            while (!inflater.finished()) {
                int count = inflater.inflate(buffer);
                if (count == 0) {
                    break;                          // needs input / dictionary: stop
                }
                bos.write(buffer, 0, count);
            }
        } catch (DataFormatException e) {
            // keep whatever was decoded before the error
        } finally {
            inflater.end();
        }
        return bos.size() > 0 ? bos.toByteArray() : null;
    }
}
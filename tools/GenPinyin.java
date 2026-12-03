import com.ibm.icu.text.Transliterator;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.text.Normalizer;
import java.util.*;

/**
 * 离线拼音生成器：给药物名称 / 商品名补「空格音节」拼音。
 * 用法：java -cp ".;icu4j.jar" GenPinyin <input.tsv> <output.tsv>
 * 输入：每行 "类别\t名称\t商品名1,商品名2"
 * 输出：每行 "名称\t音节\ttp\t首字母\t商品1:音节|...".
 */
public class GenPinyin {
    // 与 app 内 Polyphone.kt 同源的词级多音字覆盖（药物常用）。
    private static final Map<String, String> PHRASES = new LinkedHashMap<>();

    private static void p(String word, String py) { PHRASES.put(word, py); }

    static {
        p("白术", "bai zhu"); p("苍术", "cang zhu"); p("莪术", "e zhu");
        p("川芎", "chuan xiong"); p("阿胶", "e jiao"); p("厚朴", "hou po");
        p("桔梗", "jie geng"); p("薄荷", "bo he"); p("熟地黄", "shu di huang");
        p("生地黄", "sheng di huang"); p("地黄", "di huang");
        p("海螵蛸", "hai piao xiao"); p("瓦楞子", "wa leng zi");
        p("法半夏", "fa ban xia"); p("姜半夏", "jiang ban xia"); p("清半夏", "qing ban xia");
        p("半夏", "ban xia"); p("麻黄根", "ma huang gen"); p("麻黄", "ma huang");
        p("滑石", "hua shi"); p("石菖蒲", "shi chang pu"); p("菖蒲", "chang pu");
        p("麸炒白术", "fu chao bai zhu"); p("土炒白术", "tu chao bai zhu");
        p("荜茇", "bi ba"); p("荜澄茄", "bi cheng qie"); p("阿魏", "a wei");
        p("没药", "mo yao"); p("重楼", "chong lou"); p("诃子", "he zi");
        p("秦艽", "qin jiao"); p("栀子", "zhi zi"); p("枸杞", "gou qi");
        p("蛤壳", "ge ke"); p("荨麻", "xun ma"); p("茜草", "qian cao");
        p("藏红花", "zang hong hua"); p("柴胡", "chai hu"); p("大枣", "da zao");
        p("生姜", "sheng jiang"); p("干姜", "gan jiang"); p("甘草", "gan cao");
        p("当归", "dang gui"); p("鹿茸", "lu rong"); p("龟甲", "gui jia");
        p("鳖甲", "bie jia"); p("柴胡", "chai hu"); p("黄芪", "huang qi");
        p("黄芩", "huang qin"); p("黄连", "huang lian"); p("大黄", "da huang");
        p("茯苓", "fu ling"); p("桂枝", "gui zhi"); p("陈皮", "chen pi");
        p("附子", "fu zi"); p("金银花", "jin yin hua");
        p("党参", "dang shen"); p("人参", "ren shen"); p("丹参", "dan shen");
        p("沙参", "sha shen"); p("玄参", "xuan shen"); p("苦参", "ku shen");
        p("西洋参", "xi yang shen"); p("太子参", "tai zi shen");
        p("川芎嗪", "chuan xiong qin");
    }

    public static void main(String[] args) throws Exception {
        if (args.length < 2) {
            System.err.println("usage: GenPinyin <input.tsv> <output.tsv>");
            System.exit(2);
        }
        String in = args[0], out = args[1];
        Transliterator trans = Transliterator.getInstance("Han-Latin");
        List<String> lines = Files.readAllLines(Paths.get(in), StandardCharsets.UTF_8);
        try (BufferedWriter w = Files.newBufferedWriter(Paths.get(out), StandardCharsets.UTF_8)) {
            for (String line : lines) {
                if (line.isEmpty()) continue;
                String[] cols = line.split("\t", -1);
                String name = cols.length > 1 ? cols[1] : cols[0];
                String brands = cols.length > 2 ? cols[2] : "";
                w.write(name);
                w.write('\t');
                w.write(full(name, brands, trans)[0]);
                w.write('\t');
                w.write(compact(full(name, brands, trans)[0]));
                w.write('\t');
                w.write(initials(full(name, brands, trans)[0]));
                w.write('\t');
                List<String> parts = new ArrayList<>();
                for (String b : brands.split("[,，]")) {
                    if (b.trim().isEmpty()) continue;
                    parts.add(b.trim() + ":" + full(b.trim(), "", trans)[0]);
                }
                w.write(String.join("|", parts));
                w.write('\n');
            }
        }
        System.out.println("OK " + in + " -> " + out);
    }

    private static String[] full(String text, String unused, Transliterator trans) {
        List<String> arcs = new ArrayList<>();
        int i = 0;
        while (i < text.length()) {
            String matched = null;
            for (String key : PHRASES.keySet()) {
                if (key.length() > 1 && text.startsWith(key, i)) {
                    if (matched == null || key.length() > matched.length()) matched = key;
                }
            }
            if (matched != null) {
                arcs.add(PHRASES.get(matched));
                i += matched.length();
                continue;
            }
            char c = text.charAt(i);
            if (c < 128) {
                if (Character.isLetterOrDigit(c)) arcs.add(String.valueOf(Character.toLowerCase(c)));
                i++;
                continue;
            }
            String py = strip(trans.transliterate(String.valueOf(c)));
            if (!py.isEmpty()) arcs.add(py);
            i++;
        }
        return new String[] {String.join(" ", arcs)};
    }

    private static String strip(String s) {
        String d = Normalizer.normalize(s, Normalizer.Form.NFD);
        String lower = d.toLowerCase(Locale.ROOT);
        StringBuilder sb = new StringBuilder();
        for (char c : lower.toCharArray()) if (c >= 'a' && c <= 'z') sb.append(c);
        return sb.toString();
    }

    private static String compact(String space) { return space.replace(" ", ""); }

    private static String initials(String space) {
        StringBuilder sb = new StringBuilder();
        for (String s : space.split(" ")) if (!s.isEmpty()) sb.append(s.charAt(0));
        return sb.toString();
    }
}

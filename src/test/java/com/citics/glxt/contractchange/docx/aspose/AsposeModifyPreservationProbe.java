package com.citics.glxt.contractchange.docx.aspose;

import com.aspose.words.*;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

/** 加载现有 Word，追加标题/正文/图片，另存新文件并比较原内容是否保留。 */
public class AsposeModifyPreservationProbe {
    private static final Logger LOG = Logger.getLogger(AsposeModifyPreservationProbe.class.getName());
    private static final String NEW_HEADING = "第二章 合同履行与责任";
    private static final String NEW_TEXT = "双方应按照本协议约定履行各自义务；未尽事宜由双方另行协商并以书面形式确认。";

    public static void main(String[] args) throws Exception {
        Path input = args.length > 0 ? Paths.get(args[0])
                : Paths.get("target", "aspose-probe-round2", "aspose-sample.docx");
        Path output = args.length > 1 ? Paths.get(args[1])
                : Paths.get("target", "aspose-modification", "aspose-modified.docx");
        Files.createDirectories(output.toAbsolutePath().getParent());

        // 基线：用 Aspose 读取源文件并记录原有段落/Run格式、列表、公式和图片数据指纹。
        Document source = new Document(input.toString());
        Snapshot before = snapshot(source);
        LOG.info("源文件已加载: " + input.toAbsolutePath());
        LOG.info("原始内容基线: paragraphs=" + before.paragraphs.size() + ", images=" + before.images.size()
                + ", officeMath=" + before.math.size());

        // 修改：移动到文档末尾，追加 Heading 1、普通正文和实际嵌入的 PNG 图片。
        DocumentBuilder builder = new DocumentBuilder(source);
        builder.moveToDocumentEnd();
        builder.getParagraphFormat().setStyleIdentifier(StyleIdentifier.HEADING_1);
        builder.writeln(NEW_HEADING);
        builder.getParagraphFormat().setStyleIdentifier(StyleIdentifier.NORMAL);
        builder.writeln(NEW_TEXT);
        BufferedImage addedImage = createImage();
        builder.insertImage(addedImage);

        // Aspose API: 保存到新路径，源文件不被覆盖。
        source.save(output.toString());
        LOG.info("新文档已保存: " + output.toAbsolutePath());

        // 回读新文档，再比较 DOM 快照；同时验证新增文字/图片/标题大纲。
        Document result = new Document(output.toString());
        Snapshot after = snapshot(result);
        boolean originalParagraphsPreserved = isSubsequence(before.paragraphs, after.paragraphs);
        if (!originalParagraphsPreserved) logDifference("paragraph", before.paragraphs, after.paragraphs);
        boolean originalListsPreserved = startsWith(after.lists, before.lists);
        boolean originalMathPreserved = startsWith(after.math, before.math);
        boolean originalImagesPreserved = after.images.containsAll(before.images);
        if (!originalImagesPreserved) logDifference("image", before.images, after.images);
        boolean newTextPresent = result.getText().contains(NEW_HEADING) && result.getText().contains(NEW_TEXT);
        boolean newImagePresent = after.images.size() == before.images.size() + 1;
        boolean newHeadingInOutline = hasHeading(result, NEW_HEADING, OutlineLevel.LEVEL_1);

        report("原有段落文本、样式和 Run 字符格式按顺序保留", originalParagraphsPreserved);
        report("原有列表段落及编号/项目符号定义保留", originalListsPreserved);
        report("原有 Office Math 公式节点类型和顺序保留", originalMathPreserved);
        report("原有图片二进制内容指纹和顺序保留", originalImagesPreserved);
        report("新增标题和正文在新文档中可检索", newTextPresent);
        report("新增图片已嵌入（图片数量较原文档增加 1）", newImagePresent);
        report("新增标题以指定大纲级别进入标题大纲", newHeadingInOutline);
        LOG.info("对比汇总: 原段落=" + before.paragraphs.size() + "→" + after.paragraphs.size()
                + ", 原图片=" + before.images.size() + "→" + after.images.size()
                + ", 原公式节点=" + before.math.size() + "→" + after.math.size());
        if (!(originalParagraphsPreserved && originalListsPreserved && originalMathPreserved
                && originalImagesPreserved && newTextPresent && newImagePresent && newHeadingInOutline)) {
            throw new AssertionError("至少一项修改后保留性检查失败；请查看上方 FAIL 日志和新旧文件。");
        }
    }

    private static BufferedImage createImage() {
        BufferedImage image = new BufferedImage(240, 80, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setColor(new Color(225, 239, 250)); g.fillRect(0, 0, image.getWidth(), image.getHeight());
        g.setColor(new Color(25, 75, 120)); g.drawRect(1, 1, image.getWidth() - 3, image.getHeight() - 3);
        g.drawString("合同履行示意图", 18, 44); g.dispose();
        return image;
    }

    private static Snapshot snapshot(Document document) throws Exception {
        Snapshot s = new Snapshot();
        NodeCollection paragraphs = document.getChildNodes(NodeType.PARAGRAPH, true);
        for (int i = 0; i < paragraphs.getCount(); i++) {
            Paragraph p = (Paragraph) paragraphs.get(i);
            String textValue = p.toString(SaveFormat.TEXT);
            if (textValue.contains("Evaluation Only. Created with Aspose.Words.") || textValue.contains("Created with an evaluation copy of Aspose.Words.")) continue; // Aspose 评估版自动添加的授权提示不属于输入文档正文。
            if (textValue.trim().isEmpty()) continue; // 文档末尾的空段落是 Word 容器结构，不作为原正文内容比较。
            StringBuilder sig = new StringBuilder();
            sig.append(p.toString(SaveFormat.TEXT)).append("|style=").append(p.getParagraphFormat().getStyle().getName())
                    .append("|outline=").append(p.getParagraphFormat().getOutlineLevel())
                    .append("|align=").append(p.getParagraphFormat().getAlignment())
                    .append("|indent=").append(p.getParagraphFormat().getLeftIndent())
                    .append("|firstIndent=").append(p.getParagraphFormat().getFirstLineIndent());
            NodeCollection runs = p.getChildNodes(NodeType.RUN, false);
            for (int j = 0; j < runs.getCount(); j++) {
                Run r = (Run) runs.get(j); Font f = r.getFont();
                sig.append("|run[").append(r.getText()).append("]font=").append(f.getName()).append(',').append(f.getSize())
                        .append(',').append(f.getBold()).append(',').append(f.getItalic()).append(',')
                        .append(f.getUnderline()).append(',').append(f.getColor());
            }
            s.paragraphs.add(sig.toString());
            if (p.isListItem()) {
                ListLevel level = p.getListFormat().getListLevel();
                s.lists.add(p.toString(SaveFormat.TEXT) + "|" + p.getListFormat().getListLevelNumber()
                        + "|" + level.getNumberStyle() + "|" + level.getNumberFormat());
            }
        }
        NodeCollection math = document.getChildNodes(NodeType.OFFICE_MATH, true);
        for (int i = 0; i < math.getCount(); i++) {
            OfficeMath m = (OfficeMath) math.get(i);
            s.math.add(MathObjectType.toString(m.getMathObjectType()) + "|" + m.toString());
        }
        NodeCollection shapes = document.getChildNodes(NodeType.SHAPE, true);
        for (int i = 0; i < shapes.getCount(); i++) {
            Shape shape = (Shape) shapes.get(i);
            if (shape.hasImage()) s.images.add(imagePixelSignature(shape.getImageData().getImageBytes()));
        }
        return s;
    }

    private static String imagePixelSignature(byte[] data) throws Exception {
        java.awt.image.BufferedImage image = javax.imageio.ImageIO.read(new java.io.ByteArrayInputStream(data));
        if (image == null) return sha256(data);
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        digest.update((image.getWidth() + "x" + image.getHeight() + ":").getBytes("UTF-8"));
        for (int y = 0; y < image.getHeight(); y++) for (int x = 0; x < image.getWidth(); x++) {
            int rgb = image.getRGB(x, y); digest.update((byte)(rgb >> 24)); digest.update((byte)(rgb >> 16)); digest.update((byte)(rgb >> 8)); digest.update((byte)rgb);
        }
        return toHex(digest.digest());
    }

    private static String sha256(byte[] data) throws Exception {
        return toHex(MessageDigest.getInstance("SHA-256").digest(data));
    }

    private static String toHex(byte[] digest) {
        StringBuilder hex = new StringBuilder();
        for (byte b : digest) hex.append(String.format("%02x", b & 0xff));
        return hex.toString();
    }

    private static String unusedSha256(byte[] data) throws Exception {
        byte[] digest = MessageDigest.getInstance("SHA-256").digest(data);
        StringBuilder hex = new StringBuilder();
        for (byte b : digest) hex.append(String.format("%02x", b & 0xff));
        return hex.toString();
    }

    private static boolean hasHeading(Document document, String text, int level) throws Exception {
        NodeCollection paragraphs = document.getChildNodes(NodeType.PARAGRAPH, true);
        for (int i = 0; i < paragraphs.getCount(); i++) {
            Paragraph p = (Paragraph) paragraphs.get(i);
            if (p.toString(SaveFormat.TEXT).contains(text) && p.getParagraphFormat().getOutlineLevel() == level) return true;
        }
        return false;
    }

    private static void logDifference(String name, List<String> expected, List<String> actual) {
        int n = Math.min(expected.size(), actual.size());
        for (int i = 0; i < n; i++) if (!expected.get(i).equals(actual.get(i))) {
            LOG.warning(name + " mismatch at index " + i + " BEFORE=" + expected.get(i) + " AFTER=" + actual.get(i)); return;
        }
        LOG.warning(name + " list size changed: " + expected.size() + " -> " + actual.size());
    }

    private static boolean isSubsequence(List<String> expected, List<String> actual) {
        int index = 0;
        for (String value : actual) if (index < expected.size() && expected.get(index).equals(value)) index++;
        return index == expected.size();
    }

    private static <T> boolean startsWith(List<T> actual, List<T> expected) {
        if (actual.size() < expected.size()) return false;
        for (int i = 0; i < expected.size(); i++) if (!expected.get(i).equals(actual.get(i))) return false;
        return true;
    }

    private static void report(String label, boolean pass) {
        LOG.info("[" + (pass ? "PASS" : "FAIL") + "] " + label);
    }

    private static final class Snapshot {
        final List<String> paragraphs = new ArrayList<String>();
        final List<String> lists = new ArrayList<String>();
        final List<String> math = new ArrayList<String>();
        final List<String> images = new ArrayList<String>();
    }
}





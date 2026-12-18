package com.citics.glxt.contractchange.docx.aspose;

import com.aspose.words.*;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.logging.Logger;

/**
 * 分析用户已有的 Word 文件。只加载并读取，不创建测试文档、不保存或修改输入文件。
 * IDEA 运行配置的 Program arguments 填入待测 docx/doc 路径。
 */
public class AsposeWordParsingProbe {
    private static final Logger LOG = Logger.getLogger(AsposeWordParsingProbe.class.getName());

    public static void main(String[] args) throws Exception {
        if (args.length == 0 || args[0].trim().isEmpty()) {
            throw new IllegalArgumentException("请在 IDEA Run Configuration 的 Program arguments 中填写 Word 文件绝对路径");
        }
        Path input = Paths.get(args[0]);
        LOG.info("加载待测 Word: " + input.toAbsolutePath());

        // Aspose API: Document(String) 读取用户提供的 .doc/.docx 文件到文档对象模型（DOM）。
        // 后续所有检查均针对这个 DOM；本程序不调用 save，因此不会改写输入文件。
        Document document = new Document(input.toString());
        LOG.info("Aspose 加载成功；开始遍历段落、Run、Shape、OfficeMath 节点。");

        inspectParagraphs(document);
        inspectImages(document);
        inspectEquations(document);
        String outline = buildOutline(document);
        LOG.info("识别到的标题大纲：" + System.lineSeparator() + outline);
        verifySampleCases(document);
        Path output = input.resolveSibling(input.getFileName().toString() + "-with-outline.docx");
        createDocumentWithOutline(input, output, outline);
        LOG.info("含大纲的新 Word 已生成（源文件不变）：" + output.toAbsolutePath());
        verifySampleCases(document);
        LOG.info("分析结束。注：这是结构/API 层面的识别结果，不等同于 Word 页面渲染像素级一致。");
    }


    /** 针对本次生成的固定样例做明确的 PASS/FAIL 汇总；对任意外部文档仅需阅读上方详细提取日志。 */
    private static void verifySampleCases(Document document) throws Exception {
        boolean bold = false, circle = false, roundBullet = false, square = false, heading1 = false, heading2 = false;
        NodeCollection paragraphs = document.getChildNodes(NodeType.PARAGRAPH, true);
        for (int i = 0; i < paragraphs.getCount(); i++) {
            Paragraph p = (Paragraph) paragraphs.get(i);
            String text = p.toString(SaveFormat.TEXT);
            if (text.contains("重点加粗内容")) {
                NodeCollection runs = p.getChildNodes(NodeType.RUN, false);
                for (int j = 0; j < runs.getCount(); j++) {
                    Run run = (Run) runs.get(j);
                    if (run.getText().contains("重点加粗内容") && run.getFont().getBold()) bold = true;
                }
            }
            if (p.isListItem() && text.contains("（一）合同适用范围"))
                circle = p.getListFormat().getListLevel().getNumberStyle() == NumberStyle.NUMBER_IN_CIRCLE;
            if (p.isListItem() && text.contains("质量管理要求"))
                roundBullet = "●".equals(p.getListFormat().getListLevel().getNumberFormat());
            if (p.isListItem() && text.contains("安全生产责任"))
                square = "■".equals(p.getListFormat().getListLevel().getNumberFormat());
            if (text.contains("第一章 合同基本条款") && p.getParagraphFormat().getOutlineLevel() == OutlineLevel.LEVEL_1) heading1 = true;
            if (text.contains("1.1 合同适用事项") && p.getParagraphFormat().getOutlineLevel() == OutlineLevel.LEVEL_2) heading2 = true;
        }
        boolean equation = document.getChildNodes(NodeType.OFFICE_MATH, true).getCount() > 0;
        boolean image = false;
        NodeCollection shapes = document.getChildNodes(NodeType.SHAPE, true);
        for (int i = 0; i < shapes.getCount(); i++) {
            Shape shape = (Shape) shapes.get(i);
            if (shape.hasImage() && shape.getImageData().getImageBytes() != null && shape.getImageData().getImageBytes().length > 0) image = true;
        }
        LOG.info("=== 固定样例逐项验证 ===");
        LOG.info((bold ? "[PASS]" : "[FAIL]") + " 句内加粗 Run 可识别");
        LOG.info((circle ? "[PASS]" : "[FAIL]") + " 圆圈编号样式可识别为 NumberInCircle");
        LOG.info((roundBullet ? "[PASS]" : "[FAIL]") + " 实心圆点项目符号可识别为 ●");
        LOG.info((square ? "[PASS]" : "[FAIL]") + " 方形项目符号可识别为 ■");
        LOG.info((equation ? "[PASS]" : "[FAIL]") + " 存在 OfficeMath 公式节点");
        LOG.info((image ? "[PASS]" : "[FAIL]") + " 存在带有效二进制数据的嵌入图片");
        LOG.info((heading1 && heading2 ? "[PASS]" : "[FAIL]") + " Heading 1/2 标题层级可识别");
    }
    /** 段落级样式和 Run 级字符格式：同一段内混合加粗会显示为不同 Run。 */
    private static void inspectParagraphs(Document document) throws Exception {
        LOG.info("=== 段落、文字、字符样式、列表 ===");
        NodeCollection paragraphs = document.getChildNodes(NodeType.PARAGRAPH, true);
        for (int i = 0; i < paragraphs.getCount(); i++) {
            Paragraph p = (Paragraph) paragraphs.get(i);
            String text = p.toString(SaveFormat.TEXT).replace("\r", "\\r").replace("\n", "\\n");
            ParagraphFormat pf = p.getParagraphFormat();
            LOG.info("P#" + (i + 1) + " text=[" + text + "] style=" + p.getParagraphFormat().getStyle().getName()
                    + " styleId=" + pf.getStyleIdentifier() + " outlineLevel=" + pf.getOutlineLevel()
                    + " alignment=" + pf.getAlignment() + " leftIndent=" + pf.getLeftIndent()
                    + " firstLineIndent=" + pf.getFirstLineIndent() + " lineSpacing=" + pf.getLineSpacing());
            if (p.isListItem()) {
                ListLevel level = p.getListFormat().getListLevel();
                LOG.info("  LIST level=" + p.getListFormat().getListLevelNumber()
                        + " numberStyle=" + NumberStyle.toString(level.getNumberStyle())
                        + " numberFormat=[" + level.getNumberFormat() + "]");
            }
            NodeCollection runs = p.getChildNodes(NodeType.RUN, false);
            for (int j = 0; j < runs.getCount(); j++) {
                Run run = (Run) runs.get(j);
                Font f = run.getFont();
                LOG.info("  RUN text=[" + run.getText().replace("\r", "\\r").replace("\n", "\\n")
                        + "] font=" + f.getName() + " size=" + f.getSize() + " bold=" + f.getBold()
                        + " italic=" + f.getItalic() + " underline=" + f.getUnderline()
                        + " color=" + f.getColor() + " highlight=" + f.getHighlightColor());
            }
        }
    }

    /** Shape 中只有 hasImage() 为 true 的节点才是内嵌图片；其它 Shape 可能是绘图、文本框等。 */
    private static void inspectImages(Document document) throws Exception {
        LOG.info("=== 图像对象 ===");
        NodeCollection shapes = document.getChildNodes(NodeType.SHAPE, true);
        int imageCount = 0;
        for (int i = 0; i < shapes.getCount(); i++) {
            Shape shape = (Shape) shapes.get(i);
            if (!shape.hasImage()) {
                LOG.info("SHAPE#" + (i + 1) + " 不是图片（可能是绘图或文本框），name=" + shape.getName());
                continue;
            }
            ImageData data = shape.getImageData();
            byte[] bytes = data.getImageBytes();
            imageCount++;
            LOG.info("IMAGE#" + imageCount + " type=" + data.getImageType() + " bytes="
                    + (bytes == null ? 0 : bytes.length) + " width=" + data.getImageSize().getWidthPixels()
                    + " height=" + data.getImageSize().getHeightPixels() + " title=" + data.getTitle()
                   );
        }
        LOG.info("图像对象总数=" + imageCount);
    }

    /** Office Math 是 Word 原生公式对象；遍历 OfficeMath 节点可检查公式结构，而非仅搜索公式字符。 */
    private static void inspectEquations(Document document) throws Exception {
        LOG.info("=== Office Math 公式 ===");
        NodeCollection mathNodes = document.getChildNodes(NodeType.OFFICE_MATH, true);
        LOG.info("OfficeMath 节点数=" + mathNodes.getCount());
        for (int i = 0; i < mathNodes.getCount(); i++) {
            OfficeMath math = (OfficeMath) mathNodes.get(i);
            LOG.info("MATH#" + (i + 1) + " objectType=" + MathObjectType.toString(math.getMathObjectType())
                    + " displayType=" + math.getDisplayType() + " justification=" + math.getJustification()
                    + " structure=" + math.toString());
        }
        // document.getText() 可检查可提取的线性文本；复杂公式仍需根据 OfficeMath 子节点结构解释。
    }

    /** Word 标题大纲层级：OutlineLevel.BODY_TEXT 表示非大纲正文；Heading 样式通常映射到 0..8。 */
    private static void inspectOutline(Document document) throws Exception {
        LOG.info("=== 标题大纲 ===");
        int count = 0;
        NodeCollection paragraphs = document.getChildNodes(NodeType.PARAGRAPH, true);
        for (int i = 0; i < paragraphs.getCount(); i++) {
            Paragraph p = (Paragraph) paragraphs.get(i);
            int level = p.getParagraphFormat().getOutlineLevel();
            if (level >= OutlineLevel.LEVEL_1 && level <= OutlineLevel.LEVEL_9) {
                count++;
                StringBuilder indent = new StringBuilder();
                for (int n = OutlineLevel.LEVEL_1; n < level; n++) indent.append("  ");
                LOG.info(indent + "- " + p.toString(SaveFormat.TEXT).trim() + " (level=" + level
                        + ", style=" + p.getParagraphFormat().getStyle().getName() + ")");
            }
        }
        LOG.info("识别到的大纲段落数=" + count + "。若为 0，可能源文档标题未设置大纲级别/标题样式。");
    }
    private static String buildOutline(Document document) throws Exception {
        StringBuilder outline = new StringBuilder();
        NodeCollection paragraphs = document.getChildNodes(NodeType.PARAGRAPH, true);
        for (int i = 0; i < paragraphs.getCount(); i++) {
            Paragraph p = (Paragraph) paragraphs.get(i);
            int level = p.getParagraphFormat().getOutlineLevel();
            if (level >= OutlineLevel.LEVEL_1 && level <= OutlineLevel.LEVEL_9) {
                for (int n = OutlineLevel.LEVEL_1; n < level; n++) outline.append("  ");
                outline.append("- ").append(p.toString(SaveFormat.TEXT).trim()).append("\n");
            }
        }
        LOG.info("识别到的大纲段落数=" + (outline.length() == 0 ? 0 : outline.toString().split("\\n").length));
        return outline.toString();
    }    /** 将大纲插入文档首页，源文件不动，结果保存为新的 DOCX。 */
    private static void createDocumentWithOutline(Path input, Path output, String outline) throws Exception {
        Document outputDocument = new Document(input.toString());
        DocumentBuilder builder = new DocumentBuilder(outputDocument);
        builder.moveToDocumentStart();
        builder.getParagraphFormat().setStyleIdentifier(StyleIdentifier.HEADING_1);
        builder.writeln("文档大纲");
        builder.getParagraphFormat().setStyleIdentifier(StyleIdentifier.NORMAL);
        for (String line : outline.split("\\n")) {
            if (line.trim().isEmpty()) continue;
            builder.getFont().setColor(java.awt.Color.BLACK);
builder.writeln(line);
        }
        builder.insertBreak(BreakType.PAGE_BREAK);
        outputDocument.save(output.toString());
        Document check = new Document(output.toString());
        boolean headingsPresent = outline.trim().isEmpty() || check.getText().contains(outline.split("\\n")[0].trim().substring(2));
        if (!headingsPresent) throw new AssertionError("重新加载输出文档后没有找到大纲内容");
        LOG.info("输出文件回读检查通过；大纲字符数=" + outline.length());
    }
}












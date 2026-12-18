package com.citics.glxt.contractchange.docx.aspose;

import com.aspose.words.*;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.logging.Logger;

/** 独立的测试样例生成器：只负责创建一份覆盖指定特征的 DOCX。 */
public class AsposeWordSampleFactory {
    private static final Logger LOG = Logger.getLogger(AsposeWordSampleFactory.class.getName());

    public static void main(String[] args) throws Exception {
        Path output = args.length == 0 ? Paths.get("target", "aspose-probe") : Paths.get(args[0]);
        Files.createDirectories(output);
        Path file = output.resolve("aspose-sample.docx");
        Document doc = new Document();
        DocumentBuilder b = new DocumentBuilder(doc);

        // 标题大纲：使用 Word 内置 Heading 1/2 样式。
        b.getParagraphFormat().setStyleIdentifier(StyleIdentifier.HEADING_1);
        b.writeln("第一章 合同基本条款");
        b.getParagraphFormat().setStyleIdentifier(StyleIdentifier.NORMAL);

        // 句内混合格式：普通文字与加粗 Run 位于同一段落。
        b.write("本合同条款包含一般约定及");
        b.getFont().setBold(true);
        b.write("重点加粗内容");
        b.getFont().setBold(false);
        b.writeln("，双方应按本条约定履行。");

        b.getParagraphFormat().setStyleIdentifier(StyleIdentifier.HEADING_2);
        b.writeln("1.1 合同适用事项");
        b.getParagraphFormat().setStyleIdentifier(StyleIdentifier.NORMAL);

        // 圆圈数字编号：设置 Word 列表级别 NumberStyle.NUMBER_IN_CIRCLE。
        b.getListFormat().applyNumberDefault();
        b.getListFormat().getListLevel().setNumberStyle(NumberStyle.NUMBER_IN_CIRCLE);
        b.writeln("（一）合同适用范围");
        b.getListFormat().removeNumbers();

        // 圆形项目符号：设置列表级别编号格式为实心圆点字符（U+25CF）。
        b.getListFormat().applyBulletDefault();
        b.getListFormat().getListLevel().setNumberStyle(NumberStyle.BULLET);
        b.getListFormat().getListLevel().setNumberFormat("●");
        b.writeln("质量管理要求");
        b.getListFormat().removeNumbers();
        // 方形项目符号：设置列表级别编号格式为黑色方块字符。
        b.getListFormat().applyBulletDefault();
        b.getListFormat().getListLevel().setNumberStyle(NumberStyle.BULLET);
        b.getListFormat().getListLevel().setNumberFormat("■");
        b.writeln("安全生产责任");
        b.getListFormat().removeNumbers();

        b.writeln("费用计算方式：");
        // 通过 Aspose HTML 导入接口插入 MathML，供解析端检查 OfficeMath 节点。
        b.insertHtml("<math xmlns=\"http://www.w3.org/1998/Math/MathML\"><mrow><mi>总价</mi><mo>=</mo><mi>单价</mi><mo>×</mo><mi>数量</mi></mrow></math>");
        b.writeln("");

        b.writeln("图片：下图为本协议相关资料图示。");
        BufferedImage image = new BufferedImage(160, 70, BufferedImage.TYPE_INT_RGB);
        java.awt.Graphics2D graphics = image.createGraphics();
        graphics.setColor(Color.ORANGE);
        graphics.fillRect(0, 0, image.getWidth(), image.getHeight());
        graphics.setColor(Color.BLACK);
        graphics.drawString("合同资料图示", 12, 38);
        graphics.dispose();
        b.insertImage(image);

        b.getParagraphFormat().setStyleIdentifier(StyleIdentifier.HEADING_1);
        b.writeln("第二章 结算与付款");
        b.getParagraphFormat().setStyleIdentifier(StyleIdentifier.HEADING_2);
        b.writeln("2.1 价款计算");
        b.getParagraphFormat().setStyleIdentifier(StyleIdentifier.NORMAL);
        b.writeln("双方应依本协议约定及时完成价款结算，普通条款不纳入标题大纲。");

        // 生成样例文件；之后由 AsposeWordParsingProbe 作为“已有文件”加载和分析。
        doc.save(file.toString());
        LOG.info("测试 Word 已创建: " + file.toAbsolutePath());
    }
}







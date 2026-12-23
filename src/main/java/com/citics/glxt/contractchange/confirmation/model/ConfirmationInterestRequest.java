package com.citics.glxt.contractchange.confirmation.model;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;
import java.util.List;

@Data
@ApiModel("询证数据同步请求")
public class ConfirmationInterestRequest {
    /** 询证版本号，直接写入数据库 INSTID 字段。 */
    @NotBlank(message = "bbh不能为空")
    @ApiModelProperty(value = "版本号", required = true, example = "10001")
    private String bbh;

    /** 总接口日期，格式为 yyyyMMdd。 */
    @NotNull(message = "rq不能为空")
    @Pattern(regexp = "\\d{8}", message = "rq格式必须为yyyyMMdd")
    @ApiModelProperty(value = "询证日期，格式yyyyMMdd", required = true, example = "20260630")
    private String rq;

    /** 传给各上游接口的产品代码集合，最多 50 个。 */
    @NotEmpty(message = "cpdms不能为空")
    @Size(max = 50, message = "产品代码最多50个")
    @ApiModelProperty(value = "产品代码集合", required = true, example = "[\"SD0791\",\"SD0792\"]")
    private List<String> cpdms;

    /** 函证类型：5 调用利息及费用接口，6 调用资产及费用接口。 */
    @NotNull(message = "hzlx不能为空")
    @Min(value = 5, message = "hzlx仅支持5或6")
    @Max(value = 6, message = "hzlx仅支持5或6")
    @ApiModelProperty(value = "函证类型，仅支持5或6", required = true, example = "5")
    private Integer hzlx;
}

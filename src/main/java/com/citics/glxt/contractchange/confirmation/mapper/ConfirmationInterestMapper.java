package com.citics.glxt.contractchange.confirmation.mapper;

import com.citics.glxt.contractchange.confirmation.model.ConfirmationInterestDO;
import com.citics.glxt.contractchange.confirmation.model.ProductFeeDO;
import org.apache.ibatis.annotations.Param;

/** 询证数据的 SQL 接口，具体语句定义在对应的 Mapper XML 中。 */
public interface ConfirmationInterestMapper {
    /** 读取 TSYSPARAM 中 ID=935 的托管银行利息接口地址。 */
    String selectApiUrl();

    /** 读取 TSYSPARAM 中 ID=936 的投资者资产询证接口地址。 */
    String selectInvestorConfirmationApiUrl();

    /** 读取 TSYSPARAM 中 ID=937 的费用明细接口地址。 */
    String selectDetailFeeApiUrl();

    /** 删除指定版本号的托管银行利息旧数据。 */
    int deleteByInstId(@Param("instId") String instId);

    /** 插入一条托管银行利息数据，并通过指定序列生成主键。 */
    int insert(ConfirmationInterestDO row);

    /** 删除指定版本号的投资者资产旧数据。 */
    int deleteInvestorAssetsByInstId(@Param("instId") String instId);

    /** 插入一条投资者资产数据，并通过指定序列生成主键。 */
    int insertInvestorAsset(com.citics.glxt.contractchange.confirmation.model.InvestorConfirmationDO row);

    /** 删除指定版本号的产品费用旧数据。 */
    int deleteProductFeesByInstId(@Param("instId") String instId);

    /** 插入一条产品费用记录，并通过指定序列生成主键。 */
    int insertProductFee(ProductFeeDO row);
}

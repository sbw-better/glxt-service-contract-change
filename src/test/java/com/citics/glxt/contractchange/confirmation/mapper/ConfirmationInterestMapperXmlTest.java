package com.citics.glxt.contractchange.confirmation.mapper;

import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.session.Configuration;
import org.apache.ibatis.type.JdbcType;
import org.junit.Test;
import com.citics.glxt.contractchange.confirmation.config.ConfirmationApiConfig;

import java.io.InputStream;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class ConfirmationInterestMapperXmlTest {
    @Test
    public void shouldUseConfiguredParameterAndSequenceForPersistence() throws Exception {
        Configuration configuration = new Configuration();
        String resource = "mybatis/mapper/confirmation/ConfirmationInterestMapper.xml";
        try (InputStream stream = getClass().getClassLoader().getResourceAsStream(resource)) {
            org.junit.Assert.assertNotNull(stream);
            new XMLMapperBuilder(stream, configuration, resource, configuration.getSqlFragments()).parse();
        }

        String namespace = ConfirmationInterestMapper.class.getName() + ".";
        org.apache.ibatis.mapping.BoundSql apiUrlBoundSql = configuration
                .getMappedStatement(namespace + "selectApiUrl")
                .getBoundSql(java.util.Collections.singletonMap("id", ConfirmationApiConfig.DETAIL_FEES.getParameterId()));
        String select = apiUrlBoundSql.getSql().replaceAll("\\s+", " ").toUpperCase();
        String delete = configuration.getMappedStatement(namespace + "deleteByInstId")
                .getBoundSql(java.util.Collections.singletonMap("instId", "V1")).getSql()
                .replaceAll("\\s+", " ").toUpperCase();
        String insert = configuration.getMappedStatement(namespace + "insert")
                .getBoundSql(new com.citics.glxt.contractchange.confirmation.model.ConfirmationInterestDO())
                .getSql().replaceAll("\\s+", " ").toUpperCase();
        String investorDelete = configuration.getMappedStatement(namespace + "deleteInvestorAssetsByInstId")
                .getBoundSql(java.util.Collections.singletonMap("instId", "V1")).getSql()
                .replaceAll("\\s+", " ").toUpperCase();
        String investorInsert = configuration.getMappedStatement(namespace + "insertInvestorAsset")
                .getBoundSql(new com.citics.glxt.contractchange.confirmation.model.InvestorConfirmationDO())
                .getSql().replaceAll("\\s+", " ").toUpperCase();
        String feeDelete = configuration.getMappedStatement(namespace + "deleteProductFeesByInstId")
                .getBoundSql(java.util.Collections.singletonMap("instId", "V1")).getSql()
                .replaceAll("\\s+", " ").toUpperCase();
        String feeInsert = configuration.getMappedStatement(namespace + "insertProductFee")
                .getBoundSql(new com.citics.glxt.contractchange.confirmation.model.ProductFeeDO())
                .getSql().replaceAll("\\s+", " ").toUpperCase();

        assertTrue(select.contains("FROM TSYSPARAM WHERE ID = ?"));
        assertEquals(JdbcType.NUMERIC, apiUrlBoundSql.getParameterMappings().get(0).getJdbcType());
        assertEquals(935, ConfirmationApiConfig.CUSTODY_INTEREST.getParameterId());
        assertEquals(936, ConfirmationApiConfig.INVESTOR_ASSETS.getParameterId());
        assertEquals(937, ConfirmationApiConfig.DETAIL_FEES.getParameterId());
        assertTrue(delete.contains("DELETE FROM TPIF_YXCKLXSRJYJLX WHERE INSTID = ?"));
        assertTrue(insert.contains("SEQ_TPIF_YXCKLXSRJYJLX.NEXTVAL"));
        assertTrue(investorDelete.contains("DELETE FROM TPIF_TZZZCLB WHERE INSTID = ?"));
        assertTrue(investorInsert.contains("SEQ_TPIF_TZZZCLB.NEXTVAL"));
        assertTrue(investorInsert.contains("TZZMC, JJFEYE, SJDWJZ, XNJZ"));
        assertTrue(feeDelete.contains("DELETE FROM TPIF_CPFYLB WHERE INSTID = ?"));
        assertTrue(feeInsert.contains("SEQ_TPIF_CPFYLB.NEXTVAL"));
        assertTrue(feeInsert.contains("FYLX, XZJZR, CPDM, BNDJTFY, BNDZFFY, SWZFFY"));
        assertEquals(JdbcType.VARCHAR, configuration.getMappedStatement(namespace + "deleteByInstId")
                .getBoundSql(java.util.Collections.singletonMap("instId", "V1"))
                .getParameterMappings().get(0).getJdbcType());
        assertEquals(JdbcType.VARCHAR, configuration.getMappedStatement(namespace + "insert")
                .getBoundSql(new com.citics.glxt.contractchange.confirmation.model.ConfirmationInterestDO())
                .getParameterMappings().get(0).getJdbcType());
        assertEquals(JdbcType.VARCHAR, configuration.getMappedStatement(namespace + "deleteInvestorAssetsByInstId")
                .getBoundSql(java.util.Collections.singletonMap("instId", "V1"))
                .getParameterMappings().get(0).getJdbcType());
        assertEquals(JdbcType.VARCHAR, configuration.getMappedStatement(namespace + "insertInvestorAsset")
                .getBoundSql(new com.citics.glxt.contractchange.confirmation.model.InvestorConfirmationDO())
                .getParameterMappings().get(0).getJdbcType());
        assertEquals(JdbcType.VARCHAR, configuration.getMappedStatement(namespace + "deleteProductFeesByInstId")
                .getBoundSql(java.util.Collections.singletonMap("instId", "V1"))
                .getParameterMappings().get(0).getJdbcType());
        assertEquals(JdbcType.VARCHAR, configuration.getMappedStatement(namespace + "insertProductFee")
                .getBoundSql(new com.citics.glxt.contractchange.confirmation.model.ProductFeeDO())
                .getParameterMappings().get(0).getJdbcType());
    }
}

package com.citics.glxt.contractchange.confirmation.service;

import com.citics.glxt.contractchange.confirmation.mapper.ConfirmationInterestMapper;
import com.citics.glxt.contractchange.confirmation.model.ConfirmationInterestDO;
import com.citics.glxt.contractchange.confirmation.model.InvestorConfirmationDO;
import com.citics.glxt.contractchange.confirmation.model.ProductFeeDO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Slf4j
public class ConfirmationInterestPersistenceService {
    private final ConfirmationInterestMapper mapper;

    public ConfirmationInterestPersistenceService(ConfirmationInterestMapper mapper) {
        this.mapper = mapper;
    }

    /**
     * 在单个事务中替换一个版本号对应的完整快照。本方法由独立 Spring Bean 提供事务代理，
     * 删除和所有插入处于同一事务；任一插入失败都会向外抛出异常并回滚整批操作。
     */
    @Transactional(rollbackFor = Exception.class)
    public int replaceForInstId(String instId, List<ConfirmationInterestDO> rows) {
        // 删除和所有插入共用此事务；插入失败时一并回滚。
        int deleted = mapper.deleteByInstId(instId);
        log.info("托管银行利息旧数据已进入替换事务, bbh={}, deletedCount={}, insertCount={}",
                instId, deleted, rows.size());
        int inserted = 0;
        try {
            for (int index = 0; index < rows.size(); index++) {
                ConfirmationInterestDO row = rows.get(index);
                row.setInstId(instId);
                int affected = mapper.insert(row);
                if (affected != 1) {
                    throw new IllegalStateException("写入托管银行利息记录行数异常");
                }
                inserted += affected;
            }
            log.info("托管银行利息替换事务写入完成, bbh={}, deletedCount={}, insertedCount={}",
                    instId, deleted, inserted);
            return inserted;
        } catch (RuntimeException ex) {
            log.error("托管银行利息替换事务发生异常，将回滚, bbh={}, deletedCount={}, insertedCount={}, failedRowIndex={}",
                    instId, deleted, inserted, inserted, ex);
            throw ex;
        }
    }

    /** 上游响应通过校验后，在单个事务中替换投资者资产数据。 */
    @Transactional(rollbackFor = Exception.class)
    public int replaceInvestorAssetsForInstId(String instId, List<InvestorConfirmationDO> rows) {
        int deleted = mapper.deleteInvestorAssetsByInstId(instId);
        log.info("投资者资产旧数据已进入替换事务, bbh={}, deletedCount={}, insertCount={}",
                instId, deleted, rows.size());
        int inserted = 0;
        try {
            for (InvestorConfirmationDO row : rows) {
                row.setInstId(instId);
                int affected = mapper.insertInvestorAsset(row);
                if (affected != 1) {
                    throw new IllegalStateException("写入投资者资产记录行数异常");
                }
                inserted += affected;
            }
            log.info("投资者资产替换事务写入完成, bbh={}, deletedCount={}, insertedCount={}",
                    instId, deleted, inserted);
            return inserted;
        } catch (RuntimeException ex) {
            log.error("投资者资产替换事务发生异常，将回滚, bbh={}, deletedCount={}, insertedCount={}",
                    instId, deleted, inserted, ex);
            throw ex;
        }
    }

    /** 上游返回有效费用记录后，在单个事务中替换该实例的费用快照。 */
    @Transactional(rollbackFor = Exception.class)
    public int replaceProductFeesForInstId(String instId, List<ProductFeeDO> rows) {
        int deleted = mapper.deleteProductFeesByInstId(instId);
        log.info("产品费用旧数据已进入替换事务, bbh={}, deletedCount={}, insertCount={}",
                instId, deleted, rows.size());
        int inserted = 0;
        try {
            for (ProductFeeDO row : rows) {
                row.setInstId(instId);
                int affected = mapper.insertProductFee(row);
                if (affected != 1) {
                    throw new IllegalStateException("写入产品费用记录行数异常");
                }
                inserted += affected;
            }
            log.info("产品费用替换事务写入完成, bbh={}, deletedCount={}, insertedCount={}",
                    instId, deleted, inserted);
            return inserted;
        } catch (RuntimeException ex) {
            log.error("产品费用替换事务发生异常，将回滚, bbh={}, deletedCount={}, insertedCount={}",
                    instId, deleted, inserted, ex);
            throw ex;
        }
    }
}

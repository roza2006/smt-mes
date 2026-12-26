package com.smtmes.mapper;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;
import java.util.Map;

@Mapper
public interface MesMapper {

    @Select("select * from equipment order by sort_no, id")
    List<Map<String, Object>> equipmentList();

    @Select("select * from work_order order by id desc")
    List<Map<String, Object>> workOrderList();

    @Select("select * from work_order where id = #{id}")
    Map<String, Object> workOrderById(@Param("id") Long id);

    @Select("select * from work_order_step where work_order_id = #{id} order by id")
    List<Map<String, Object>> workOrderSteps(@Param("id") Long id);

    @Select("select * from board order by id desc")
    List<Map<String, Object>> boards();

    @Select("select * from board where board_sn = #{sn}")
    Map<String, Object> boardBySn(@Param("sn") String sn);

    @Select("select * from board_material where board_sn = #{sn} order by id")
    List<Map<String, Object>> boardMaterials(@Param("sn") String sn);

    @Select("select * from trace_event where board_sn = #{sn} order by event_time, id")
    List<Map<String, Object>> traceEvents(@Param("sn") String sn);

    @Select("select * from inspection_record where board_sn = #{sn} order by inspect_time, id")
    List<Map<String, Object>> inspectionsByBoard(@Param("sn") String sn);

    @Select("select * from inspection_record order by inspect_time desc, id desc")
    List<Map<String, Object>> allInspections();

    @Select("select * from defect_record order by report_time desc, id desc")
    List<Map<String, Object>> defects();

    @Select("select * from defect_record where board_sn = #{sn} order by report_time desc, id desc")
    List<Map<String, Object>> defectsByBoard(@Param("sn") String sn);

    @Select("select * from defect_record where id = #{id}")
    Map<String, Object> defectById(@Param("id") Long id);

    @Select("select d.* from defect_record d join board_material bm on d.board_sn = bm.board_sn where bm.batch_no = #{batch} order by d.report_time desc, d.id desc")
    List<Map<String, Object>> defectsByBatch(@Param("batch") String batch);

    @Select("select distinct board_sn from board_material where batch_no = #{batch} order by board_sn")
    List<String> boardsByBatch(@Param("batch") String batch);

    @Select("select * from material_batch order by id")
    List<Map<String, Object>> materialBatches();

    @Select("select * from material_batch where batch_no = #{batch}")
    Map<String, Object> materialBatchByNo(@Param("batch") String batch);

    @Select("select * from material_setup order by id")
    List<Map<String, Object>> materialSetups();

    @Select("select * from bom_item where work_order_id = #{workOrderId} order by id")
    List<Map<String, Object>> bomItems(@Param("workOrderId") Long workOrderId);

    @Select("select * from bom_item where work_order_id = #{workOrderId} and equipment_code = #{equipmentCode} and slot_no = #{slotNo}")
    Map<String, Object> bomItem(@Param("workOrderId") Long workOrderId,
                               @Param("equipmentCode") String equipmentCode,
                               @Param("slotNo") String slotNo);

    @Select("select * from first_article where work_order_id = #{workOrderId} order by id desc")
    List<Map<String, Object>> firstArticles(@Param("workOrderId") Long workOrderId);

    @Insert("insert into material_setup(work_order_id, equipment_code, slot_no, batch_no, material_name, check_result, operator, setup_time) " +
            "values(#{workOrderId}, #{equipmentCode}, #{slotNo}, #{batchNo}, #{materialName}, #{checkResult}, #{operator}, now())")
    int insertMaterialSetup(@Param("workOrderId") Long workOrderId,
                            @Param("equipmentCode") String equipmentCode,
                            @Param("slotNo") String slotNo,
                            @Param("batchNo") String batchNo,
                            @Param("materialName") String materialName,
                            @Param("checkResult") String checkResult,
                            @Param("operator") String operator);

    @Insert("insert into first_article(work_order_id, board_sn, equipment_code, result, inspector, remark, check_time) " +
            "values(#{workOrderId}, #{boardSn}, #{equipmentCode}, #{result}, #{inspector}, #{remark}, now())")
    int insertFirstArticle(@Param("workOrderId") Long workOrderId,
                           @Param("boardSn") String boardSn,
                           @Param("equipmentCode") String equipmentCode,
                           @Param("result") String result,
                           @Param("inspector") String inspector,
                           @Param("remark") String remark);

    @Insert("insert into inspection_record(board_sn, work_order_id, inspection_type, step_name, result, defect_type, measured_value, inspector, inspect_time) " +
            "values(#{boardSn}, #{workOrderId}, '首件', '首件检验', #{result}, #{defectType}, #{measuredValue}, #{inspector}, now())")
    int insertFirstArticleInspection(@Param("boardSn") String boardSn,
                                     @Param("workOrderId") Long workOrderId,
                                     @Param("result") String result,
                                     @Param("defectType") String defectType,
                                     @Param("measuredValue") String measuredValue,
                                     @Param("inspector") String inspector);

    @Update("update work_order set status = #{status} where id = #{id}")
    int updateWorkOrderStatus(@Param("id") Long id, @Param("status") String status);

    @Select("select * from worker order by id")
    List<Map<String, Object>> workers();

    @Select("select * from performance_daily order by work_date desc, id")
    List<Map<String, Object>> performance();

    @Select("select * from quality_param order by record_time desc, id desc")
    List<Map<String, Object>> qualityParams();

    @Insert("insert into defect_record(board_sn, work_order_id, defect_type, severity, position, description, photo_url, status, reporter, report_time) " +
            "values(#{boardSn}, #{workOrderId}, #{defectType}, #{severity}, #{position}, #{description}, #{photoUrl}, '待处理', #{reporter}, now())")
    int insertDefect(@Param("boardSn") String boardSn,
                     @Param("workOrderId") Long workOrderId,
                     @Param("defectType") String defectType,
                     @Param("severity") String severity,
                     @Param("position") String position,
                     @Param("description") String description,
                     @Param("photoUrl") String photoUrl,
                     @Param("reporter") String reporter);

    @Insert("insert into trace_event(board_sn, event_type, event_name, work_order_id, equipment_code, operator, material_batch, parameter, result, event_time) " +
            "values(#{boardSn}, #{eventType}, #{eventName}, #{workOrderId}, #{equipmentCode}, #{operator}, #{materialBatch}, #{parameter}, #{result}, now())")
    int insertTrace(@Param("boardSn") String boardSn,
                    @Param("eventType") String eventType,
                    @Param("eventName") String eventName,
                    @Param("workOrderId") Long workOrderId,
                    @Param("equipmentCode") String equipmentCode,
                    @Param("operator") String operator,
                    @Param("materialBatch") String materialBatch,
                    @Param("parameter") String parameter,
                    @Param("result") String result);

    @Update("update defect_record set status = #{status} where id = #{id}")
    int updateDefectStatus(@Param("id") Long id, @Param("status") String status);

    @Update("update board set status = #{status} where board_sn = #{sn}")
    int updateBoardStatus(@Param("sn") String sn, @Param("status") String status);

    @Insert("insert into rework_record(defect_id, board_sn, action, operator, result, rework_time) " +
            "values(#{defectId}, #{boardSn}, #{action}, #{operator}, #{result}, now())")
    int insertRework(@Param("defectId") Long defectId,
                     @Param("boardSn") String boardSn,
                     @Param("action") String action,
                     @Param("operator") String operator,
                     @Param("result") String result);
}

package com.smtmes.mapper;

import org.apache.ibatis.annotations.Delete;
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

    @Select("select w.*, (select count(*) from board b where b.work_order_id = w.id) board_count " +
            "from work_order w order by w.id desc")
    List<Map<String, Object>> workOrderList();

    @Select("select w.*, (select count(*) from board b where b.work_order_id = w.id) board_count " +
            "from work_order w where w.id = #{id}")
    Map<String, Object> workOrderById(@Param("id") Long id);

    @Select("select * from work_order where order_no = #{orderNo}")
    Map<String, Object> workOrderByNo(@Param("orderNo") String orderNo);

    @Select("select order_no from work_order where order_no like #{pattern}")
    List<String> workOrderNosByPrefix(@Param("pattern") String pattern);

    @Insert("insert into work_order(order_no, product_name, plan_qty, done_qty, status, production_mode, line_name, current_step, fpy, planned_start, planned_end) " +
            "values(#{orderNo}, #{productName}, #{planQty}, 0, '已排产', #{productionMode}, #{lineName}, '待首件', 0, #{plannedStart}, #{plannedEnd})")
    int insertWorkOrder(@Param("orderNo") String orderNo,
                        @Param("productName") String productName,
                        @Param("planQty") int planQty,
                        @Param("productionMode") String productionMode,
                        @Param("lineName") String lineName,
                        @Param("plannedStart") String plannedStart,
                        @Param("plannedEnd") String plannedEnd);

    @Update("update work_order set product_name = #{productName}, plan_qty = #{planQty}, line_name = #{lineName}, " +
            "planned_start = #{plannedStart}, planned_end = #{plannedEnd} where id = #{id}")
    int updateWorkOrder(@Param("id") Long id,
                        @Param("productName") String productName,
                        @Param("planQty") int planQty,
                        @Param("lineName") String lineName,
                        @Param("plannedStart") String plannedStart,
                        @Param("plannedEnd") String plannedEnd);

    @Insert("insert into work_order_step(work_order_id, step_code, step_name, equipment_code, status, progress) " +
            "values(#{workOrderId}, #{stepCode}, #{stepName}, #{equipmentCode}, 'PENDING', 0)")
    int insertWorkOrderStep(@Param("workOrderId") Long workOrderId,
                            @Param("stepCode") String stepCode,
                            @Param("stepName") String stepName,
                            @Param("equipmentCode") String equipmentCode);

    @Insert("insert into bom_item(work_order_id, equipment_code, slot_no, expected_batch_no, material_name, expected_material_code) " +
            "select #{targetId}, equipment_code, slot_no, expected_batch_no, material_name, expected_material_code " +
            "from bom_item where work_order_id = #{sourceId}")
    int copyBomItems(@Param("sourceId") Long sourceId, @Param("targetId") Long targetId);

    @Select("select * from work_order_step where work_order_id = #{id} order by id")
    List<Map<String, Object>> workOrderSteps(@Param("id") Long id);

    @Select("select * from board order by id desc")
    List<Map<String, Object>> boards();

    @Select("select * from board where board_sn = #{sn}")
    Map<String, Object> boardBySn(@Param("sn") String sn);

    @Select("select b.*, w.order_no from board b left join work_order w on b.work_order_id = w.id order by b.id desc")
    List<Map<String, Object>> boardViews();

    @Select("select board_sn from board where board_sn like #{pattern}")
    List<String> boardSnsByPrefix(@Param("pattern") String pattern);

    @Insert("insert into board(board_sn, work_order_id, product_name, status, fpy) " +
            "values(#{boardSn}, #{workOrderId}, #{productName}, '良品', 100)")
    int insertBoard(@Param("boardSn") String boardSn,
                    @Param("workOrderId") Long workOrderId,
                    @Param("productName") String productName);

    @Insert("insert into board(board_sn, work_order_id, product_name, status, fpy) " +
            "values(#{boardSn}, #{workOrderId}, #{productName}, #{status}, 100)")
    int insertBoardWithStatus(@Param("boardSn") String boardSn,
                              @Param("workOrderId") Long workOrderId,
                              @Param("productName") String productName,
                              @Param("status") String status);

    @Select("select * from board_material where board_sn = #{sn} order by id")
    List<Map<String, Object>> boardMaterials(@Param("sn") String sn);

    @Select("select * from board where work_order_id = #{workOrderId} order by id")
    List<Map<String, Object>> boardsByWorkOrder(@Param("workOrderId") Long workOrderId);

    @Select("select count(distinct t.board_sn) from trace_event t join board b on b.board_sn = t.board_sn " +
            "where b.work_order_id = #{workOrderId} and t.event_type = #{stepCode}")
    int countBoardsPassedStep(@Param("workOrderId") Long workOrderId, @Param("stepCode") String stepCode);

    @Select("select * from material_setup where work_order_id = #{workOrderId} and check_result = '通过' order by setup_time, id")
    List<Map<String, Object>> passedMaterialSetupsByOrder(@Param("workOrderId") Long workOrderId);

    @Select("select count(*) from board_material where board_sn = #{boardSn} and position = #{position}")
    int countBoardMaterialAtPosition(@Param("boardSn") String boardSn, @Param("position") String position);

    @Insert("insert into board_material(board_sn, batch_no, material_name, position) " +
            "values(#{boardSn}, #{batchNo}, #{materialName}, #{position})")
    int insertBoardMaterial(@Param("boardSn") String boardSn,
                            @Param("batchNo") String batchNo,
                            @Param("materialName") String materialName,
                            @Param("position") String position);

    @Select("select b.board_sn from board b where b.work_order_id = #{workOrderId} " +
            "and not exists (select 1 from trace_event t where t.board_sn = b.board_sn and t.event_type = #{eventType}) " +
            "order by b.id limit #{limit}")
    List<String> boardsWithoutEvent(@Param("workOrderId") Long workOrderId,
                                    @Param("eventType") String eventType,
                                    @Param("limit") int limit);

    @Select("select * from trace_event where board_sn = #{sn} order by event_time, id")
    List<Map<String, Object>> traceEvents(@Param("sn") String sn);

    @Select("select count(*) from trace_event where board_sn = #{boardSn} and event_type = #{eventType}")
    int traceEventCount(@Param("boardSn") String boardSn, @Param("eventType") String eventType);

    @Select("select * from trace_event where work_order_id = #{workOrderId} " +
            "and event_type in ('PRINT','SPI','MOUNT','REFLOW','AOI','FCT') " +
            "order by event_time desc, id desc limit 50")
    List<Map<String, Object>> recentStepEventsByOrder(@Param("workOrderId") Long workOrderId);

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

    @Update("update defect_record set photo_url = #{photoUrl} where id = #{id}")
    int updateDefectPhoto(@Param("id") Long id, @Param("photoUrl") String photoUrl);

    @Select("select count(*) from defect_record where board_sn = #{boardSn} and status in ('待处理', '返修中')")
    int countOpenDefectsByBoard(@Param("boardSn") String boardSn);

    @Select("select count(*) from defect_record where board_sn = #{boardSn} and defect_type = #{defectType} " +
            "and coalesce(position, '') = #{position} and status in ('待处理', '返修中')")
    int countOpenDefects(@Param("boardSn") String boardSn,
                         @Param("defectType") String defectType,
                         @Param("position") String position);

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

    @Select("select * from material_setup where work_order_id = #{workOrderId} order by setup_time desc, id desc")
    List<Map<String, Object>> materialSetupsByOrder(@Param("workOrderId") Long workOrderId);

    @Select("select b.*, " +
            "(select s.check_result from material_setup s where s.work_order_id = b.work_order_id " +
            "and s.equipment_code = b.equipment_code and s.slot_no = b.slot_no " +
            "order by s.setup_time desc, s.id desc limit 1) latest_result, " +
            "(select s.batch_no from material_setup s where s.work_order_id = b.work_order_id " +
            "and s.equipment_code = b.equipment_code and s.slot_no = b.slot_no " +
            "order by s.setup_time desc, s.id desc limit 1) latest_batch_no, " +
            "(select s.operator from material_setup s where s.work_order_id = b.work_order_id " +
            "and s.equipment_code = b.equipment_code and s.slot_no = b.slot_no " +
            "order by s.setup_time desc, s.id desc limit 1) latest_operator, " +
            "(select s.setup_time from material_setup s where s.work_order_id = b.work_order_id " +
            "and s.equipment_code = b.equipment_code and s.slot_no = b.slot_no " +
            "order by s.setup_time desc, s.id desc limit 1) latest_time " +
            "from bom_item b where b.work_order_id = #{workOrderId} order by b.id")
    List<Map<String, Object>> bomCheckStatus(@Param("workOrderId") Long workOrderId);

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

    @Update("update work_order set current_step = #{stepName} where id = #{id}")
    int updateWorkOrderCurrentStep(@Param("id") Long id, @Param("stepName") String stepName);

    @Update("update work_order_step set status = 'RUNNING' where work_order_id = #{id} and step_code = 'PRINT'")
    int startPrintStep(@Param("id") Long id);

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

    @Update("update board set fpy = #{fpy} where board_sn = #{sn}")
    int updateBoardFpy(@Param("sn") String sn, @Param("fpy") Integer fpy);

    @Insert("insert into rework_record(defect_id, board_sn, action, operator, result, rework_time) " +
            "values(#{defectId}, #{boardSn}, #{action}, #{operator}, #{result}, now())")
    int insertRework(@Param("defectId") Long defectId,
                     @Param("boardSn") String boardSn,
                     @Param("action") String action,
                     @Param("operator") String operator,
                     @Param("result") String result);

    @Select("select count(distinct board_sn) from defect_record where work_order_id = #{id}")
    int countDefectBoards(@Param("id") Long id);

    @Update("update work_order set fpy = #{fpy} where id = #{id}")
    int updateWorkOrderFpy(@Param("id") Long id, @Param("fpy") double fpy);

    @Update("update work_order set done_qty = #{doneQty}, status = #{status} where id = #{id}")
    int updateWorkOrderProgress(@Param("id") Long id,
                                @Param("doneQty") int doneQty,
                                @Param("status") String status);

    @Select("select * from worker where worker_no = #{workerNo}")
    Map<String, Object> workerByNo(@Param("workerNo") String workerNo);

    @Select("select * from work_session where worker_no = #{workerNo} and status = 'OPEN' order by id desc limit 1")
    Map<String, Object> openWorkSession(@Param("workerNo") String workerNo);

    @Insert("insert into work_session(worker_no, worker_name, work_date, shift, clock_in, status) " +
            "values(#{workerNo}, #{workerName}, #{workDate}, #{shift}, now(), 'OPEN')")
    int insertWorkSession(@Param("workerNo") String workerNo,
                          @Param("workerName") String workerName,
                          @Param("workDate") String workDate,
                          @Param("shift") String shift);

    @Select("select * from work_session where id = #{id}")
    Map<String, Object> workSessionById(@Param("id") Long id);

    @Update("update work_session set clock_out = now(), " +
            "work_hours = round(least(timestampdiff(second, clock_in, now()) / 3600, 16), 2), " +
            "status = 'CLOSED' where id = #{id}")
    int closeWorkSession(@Param("id") Long id);

    @Select("select * from work_session where worker_no = #{workerNo} and work_date = #{workDate} order by clock_in desc")
    List<Map<String, Object>> workSessionsByWorkerDate(@Param("workerNo") String workerNo,
                                                       @Param("workDate") String workDate);

    @Select("select coalesce(sum(work_hours), 0) from work_session " +
            "where worker_no = #{workerNo} and work_date = #{workDate} and status = 'CLOSED'")
    double workHoursOnDate(@Param("workerNo") String workerNo, @Param("workDate") String workDate);

    @Select("select * from work_session order by clock_in desc limit 100")
    List<Map<String, Object>> recentWorkSessions();

    @Update("update performance_daily set shift = #{shift}, work_hours = #{workHours} " +
            "where worker_no = #{workerNo} and work_date = #{workDate}")
    int updatePerformanceWorkHours(@Param("workerNo") String workerNo,
                                   @Param("workDate") String workDate,
                                   @Param("shift") String shift,
                                   @Param("workHours") double workHours);

    @Select("select * from performance_daily where worker_no = #{workerNo} and work_date = #{workDate} limit 1")
    Map<String, Object> performanceByWorkerDate(@Param("workerNo") String workerNo,
                                                @Param("workDate") String workDate);

    @Select("select * from equipment where id = #{id}")
    Map<String, Object> equipmentById(@Param("id") Long id);

    @Select("select * from equipment where code = #{code} limit 1")
    Map<String, Object> equipmentByCode(@Param("code") String code);

    @Select("select coalesce(max(sort_no), 0) from equipment")
    int maxEquipmentSort();

    @Insert("insert into equipment(code, name, type, status, current_work_order, progress, alert_count, x, y, z, sort_no) " +
            "values(#{code}, #{name}, #{type}, #{status}, #{currentWorkOrder}, #{progress}, #{alertCount}, #{x}, 0, 0, #{sortNo})")
    int insertEquipment(@Param("code") String code,
                        @Param("name") String name,
                        @Param("type") String type,
                        @Param("status") String status,
                        @Param("currentWorkOrder") String currentWorkOrder,
                        @Param("progress") int progress,
                        @Param("alertCount") int alertCount,
                        @Param("x") double x,
                        @Param("sortNo") int sortNo);

    @Update("update equipment set name = #{name}, type = #{type}, status = #{status}, " +
            "current_work_order = #{currentWorkOrder}, progress = #{progress}, alert_count = #{alertCount}, updated_at = now() where id = #{id}")
    int updateEquipment(@Param("id") Long id,
                        @Param("name") String name,
                        @Param("type") String type,
                        @Param("status") String status,
                        @Param("currentWorkOrder") String currentWorkOrder,
                        @Param("progress") int progress,
                        @Param("alertCount") int alertCount);

    @Delete("delete from equipment where id = #{id}")
    int deleteEquipment(@Param("id") Long id);

    @Select("select count(*) from bom_item where equipment_code = #{code}")
    int countBomByEquipmentCode(@Param("code") String code);

    @Select("select count(*) from material_setup where equipment_code = #{code}")
    int countSetupsByEquipmentCode(@Param("code") String code);

    @Select("select count(*) from work_order_step where equipment_code = #{code}")
    int countStepsByEquipmentCode(@Param("code") String code);

    @Select("select * from material_batch where id = #{id}")
    Map<String, Object> materialBatchById(@Param("id") Long id);

    @Insert("insert into material_batch(batch_no, material_code, material_name, supplier, incoming_date, qty, status) " +
            "values(#{batchNo}, #{materialCode}, #{materialName}, #{supplier}, #{incomingDate}, #{qty}, #{status})")
    int insertMaterialBatch(@Param("batchNo") String batchNo,
                            @Param("materialCode") String materialCode,
                            @Param("materialName") String materialName,
                            @Param("supplier") String supplier,
                            @Param("incomingDate") String incomingDate,
                            @Param("qty") int qty,
                            @Param("status") String status);

    @Update("update material_batch set material_code = #{materialCode}, material_name = #{materialName}, " +
            "supplier = #{supplier}, incoming_date = #{incomingDate}, qty = #{qty}, status = #{status} where id = #{id}")
    int updateMaterialBatch(@Param("id") Long id,
                            @Param("materialCode") String materialCode,
                            @Param("materialName") String materialName,
                            @Param("supplier") String supplier,
                            @Param("incomingDate") String incomingDate,
                            @Param("qty") int qty,
                            @Param("status") String status);

    @Delete("delete from material_batch where id = #{id}")
    int deleteMaterialBatch(@Param("id") Long id);

    @Select("select count(*) from board_material where batch_no = #{batchNo}")
    int countBoardMaterialByBatch(@Param("batchNo") String batchNo);

    @Select("select count(*) from material_setup where batch_no = #{batchNo}")
    int countSetupsByBatch(@Param("batchNo") String batchNo);

    @Select("select count(*) from bom_item where expected_batch_no = #{batchNo}")
    int countBomByBatch(@Param("batchNo") String batchNo);

    @Select("select * from worker where id = #{id}")
    Map<String, Object> workerById(@Param("id") Long id);

    @Insert("insert into worker(worker_no, name, role, shift, team) values(#{workerNo}, #{name}, #{role}, #{shift}, #{team})")
    int insertWorker(@Param("workerNo") String workerNo,
                     @Param("name") String name,
                     @Param("role") String role,
                     @Param("shift") String shift,
                     @Param("team") String team);

    @Update("update worker set name = #{name}, role = #{role}, shift = #{shift}, team = #{team} where id = #{id}")
    int updateWorker(@Param("id") Long id,
                     @Param("name") String name,
                     @Param("role") String role,
                     @Param("shift") String shift,
                     @Param("team") String team);

    @Delete("delete from worker where id = #{id}")
    int deleteWorker(@Param("id") Long id);

    @Select("select count(*) from auth_user where worker_no = #{workerNo}")
    int countAuthUserByWorker(@Param("workerNo") String workerNo);

    @Select("select count(*) from performance_daily where worker_no = #{workerNo}")
    int countPerformanceByWorker(@Param("workerNo") String workerNo);

    @Select("select count(*) from production_report where worker_no = #{workerNo}")
    int countReportsByWorker(@Param("workerNo") String workerNo);

    @Select("select * from bom_item where id = #{id}")
    Map<String, Object> bomItemById(@Param("id") Long id);

    @Insert("insert into bom_item(work_order_id, equipment_code, slot_no, expected_batch_no, material_name, expected_material_code) " +
            "values(#{workOrderId}, #{equipmentCode}, #{slotNo}, #{expectedBatchNo}, #{materialName}, #{expectedMaterialCode})")
    int insertBomItem(@Param("workOrderId") Long workOrderId,
                      @Param("equipmentCode") String equipmentCode,
                      @Param("slotNo") String slotNo,
                      @Param("expectedBatchNo") String expectedBatchNo,
                      @Param("materialName") String materialName,
                      @Param("expectedMaterialCode") String expectedMaterialCode);

    @Update("update bom_item set equipment_code = #{equipmentCode}, slot_no = #{slotNo}, expected_batch_no = #{expectedBatchNo}, " +
            "material_name = #{materialName}, expected_material_code = #{expectedMaterialCode} where id = #{id}")
    int updateBomItem(@Param("id") Long id,
                      @Param("equipmentCode") String equipmentCode,
                      @Param("slotNo") String slotNo,
                      @Param("expectedBatchNo") String expectedBatchNo,
                      @Param("materialName") String materialName,
                      @Param("expectedMaterialCode") String expectedMaterialCode);

    @Delete("delete from bom_item where id = #{id}")
    int deleteBomItem(@Param("id") Long id);

    @Select("select count(*) from bom_item where work_order_id = #{workOrderId} and equipment_code = #{equipmentCode} " +
            "and slot_no = #{slotNo} and id <> #{excludeId}")
    int countBomSlot(@Param("workOrderId") Long workOrderId,
                     @Param("equipmentCode") String equipmentCode,
                     @Param("slotNo") String slotNo,
                     @Param("excludeId") Long excludeId);

    @Insert("insert into performance_daily(worker_no, worker_name, work_date, shift, output_qty, fpy, rework_qty, work_hours) " +
            "values(#{workerNo}, #{workerName}, #{workDate}, #{shift}, #{outputQty}, #{fpy}, #{reworkQty}, #{workHours})")
    int insertPerformance(@Param("workerNo") String workerNo,
                          @Param("workerName") String workerName,
                          @Param("workDate") String workDate,
                          @Param("shift") String shift,
                          @Param("outputQty") int outputQty,
                          @Param("fpy") double fpy,
                          @Param("reworkQty") int reworkQty,
                          @Param("workHours") double workHours);

    @Update("update performance_daily set output_qty = #{outputQty}, rework_qty = #{reworkQty}, fpy = #{fpy} where id = #{id}")
    int updatePerformance(@Param("id") Long id,
                          @Param("outputQty") int outputQty,
                          @Param("reworkQty") int reworkQty,
                          @Param("fpy") double fpy);

    @Insert("insert into production_report(work_order_id, worker_no, worker_name, step_code, qty, report_time) " +
            "values(#{workOrderId}, #{workerNo}, #{workerName}, #{stepCode}, #{qty}, now())")
    int insertProductionReport(@Param("workOrderId") Long workOrderId,
                               @Param("workerNo") String workerNo,
                               @Param("workerName") String workerName,
                               @Param("stepCode") String stepCode,
                               @Param("qty") int qty);

    @Select("select * from work_order_step where work_order_id = #{workOrderId} and step_code = #{stepCode}")
    Map<String, Object> workOrderStepByCode(@Param("workOrderId") Long workOrderId,
                                            @Param("stepCode") String stepCode);

    @Update("update work_order_step set progress = #{progress}, status = #{status} where work_order_id = #{workOrderId} and step_code = #{stepCode}")
    int updateWorkOrderStepProgress(@Param("workOrderId") Long workOrderId,
                                    @Param("stepCode") String stepCode,
                                    @Param("progress") int progress,
                                    @Param("status") String status);

    @Select("select * from production_report where work_order_id = #{id} order by report_time desc, id desc")
    List<Map<String, Object>> productionReports(@Param("id") Long id);
}

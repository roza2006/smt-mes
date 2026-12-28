package com.smtmes.mapper;

import com.smtmes.model.AuthUser;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;
import java.util.Map;

@Mapper
public interface AuthMapper {
    @Select("select * from auth_user where username = #{username} limit 1")
    AuthUser findByUsername(@Param("username") String username);

    @Select("select * from auth_user where worker_no = #{workerNo} limit 1")
    AuthUser findByWorkerNo(@Param("workerNo") String workerNo);

    @Select("select * from auth_user where id = #{id}")
    AuthUser findById(@Param("id") Long id);

    @Select("select count(*) from auth_user")
    int count();

    @Select("select id, username, display_name, role, worker_no, enabled, created_at from auth_user order by id")
    List<Map<String, Object>> listUserViews();

    @Insert("insert into auth_user (username, password_hash, display_name, role, worker_no, enabled) " +
            "values (#{username}, #{passwordHash}, #{displayName}, #{role}, #{workerNo}, #{enabled})")
    int insert(AuthUser user);

    @Update("update auth_user set display_name = #{displayName}, role = #{role}, " +
            "worker_no = #{workerNo}, enabled = #{enabled} where id = #{id}")
    int update(AuthUser user);

    @Update("update auth_user set password_hash = #{passwordHash} where id = #{id}")
    int updatePassword(@Param("id") Long id, @Param("passwordHash") String passwordHash);
}

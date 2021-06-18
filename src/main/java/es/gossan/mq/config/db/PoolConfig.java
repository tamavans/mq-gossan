package es.gossan.mq.config.db;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.mchange.v2.c3p0.AbstractConnectionCustomizer;

public class PoolConfig extends AbstractConnectionCustomizer {
    private static Logger msLogger = LogManager.getLogger(PoolConfig.class);

    public void onAcquire(Connection c, String pdsIdt) {
        Statement statement = null;
        try {
            statement = c.createStatement();
            statement.addBatch("alter session set nls_comp=linguistic");
            statement.addBatch("alter session set nls_sort=binary_ai");
            statement.addBatch("ALTER SESSION SET CURRENT_SCHEMA=" + c.getMetaData().getUserName());
            statement.addBatch("call DBMS_APPLICATION_INFO.SET_CLIENT_INFO('MQ_GOSSAN')");
            statement.executeBatch();
        } catch (SQLException e) {
            msLogger.error("###########> Alter session failed!!! <###########", e);
        } finally {
            if (statement != null) {
                try {
                    statement.close();
                } catch (SQLException e) {
                    msLogger.error("###########> Alter session failed in CLOSE !!! <###########", e);
                }

            }
        }
    }
}
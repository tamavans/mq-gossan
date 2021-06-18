package es.gossan.mq.config.db;

import java.util.Map;
import java.util.TreeMap;

import javax.sql.DataSource;

import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionException;
import org.springframework.transaction.TransactionStatus;

import es.gossan.common.utils.Constantes;
import es.gossan.common.utils.conn.ConnectionProfile;
import es.gossan.mq.core.Context;

public class GossanProxyTransactionManager implements PlatformTransactionManager {

    private Map<String, DataSourceTransactionManager> cacheTransaction = null;

    public GossanProxyTransactionManager(Map<String, DataSource> datasources) {
        cacheTransaction = new TreeMap<String, DataSourceTransactionManager>();
        for (ConnectionProfile profile : ConnectionProfile.values()) {
            DataSource ds = datasources.get(Constantes.ContextObjectName.DATA_SOURCES + String.valueOf(profile.id()));
            if (ds != null)
                cacheTransaction.put(profile.name(), new DataSourceTransactionManager(ds));
        }
    }

    private DataSourceTransactionManager getObject() {
        return cacheTransaction.get(Context.app.getProfile().name());
    }

    @Override
    public TransactionStatus getTransaction(TransactionDefinition definition) throws TransactionException {
        return getObject().getTransaction(definition);
    }

    @Override
    public void commit(TransactionStatus status) throws TransactionException {
        getObject().commit(status);
    }

    @Override
    public void rollback(TransactionStatus status) throws TransactionException {
        getObject().rollback(status);
    }

}

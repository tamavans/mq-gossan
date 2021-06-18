package es.gossan.mq.config;

import org.apache.commons.lang3.StringUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.BeanDefinitionStoreException;
import org.springframework.beans.factory.support.BeanDefinitionRegistry;
import org.springframework.beans.factory.xml.XmlBeanDefinitionReader;
import org.springframework.core.io.FileSystemResourceLoader;
import org.springframework.core.io.ResourceLoader;

public class GossanXmlBeanDefinitionReader extends XmlBeanDefinitionReader {

    private static final Logger LOGGER = LogManager.getLogger(GossanXmlBeanDefinitionReader.class);

    private String path = "file:/home/gossan/resources/";

    public GossanXmlBeanDefinitionReader(BeanDefinitionRegistry registry) {
        super(registry);
        super.setResourceLoader(new FileSystemResourceLoader());
        String pathEnviroment = System.getenv("GOSSAN_HOME");
        if (!StringUtils.isBlank(pathEnviroment)) {
            path = pathEnviroment;
        } else {
            pathEnviroment = System.getProperty("GOSSAN_HOME");
            if (!StringUtils.isBlank(pathEnviroment)) {
                path = pathEnviroment;
            }
        }
        LOGGER.info("path: " + String.valueOf(path));
    }

    @Override
    public void setResourceLoader(ResourceLoader resourceLoader) {
    }

    @Override
    public int loadBeanDefinitions(String location) throws BeanDefinitionStoreException {
        return super.loadBeanDefinitions(path + location);
    }

}

package es.gossan.mq.app.controller;

import java.util.HashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.info.BuildProperties;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ControllerIndex {

    @Autowired
    private BuildProperties buildProperties;

    @RequestMapping("/")
    public String index() {
        return "__ GOSSAN MQ __";
    }

    @GetMapping("/version")
    public Map<String, String> version() {
        Map<String, String> map = new HashMap<String, String>();
        buildProperties.forEach(p -> {
            map.put(p.getKey(), p.getValue());
        });
        return map;
    }
}

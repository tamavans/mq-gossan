package es.gossan.mq.app.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Scope;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import es.gossan.common.dto.test.DataDTO;
import es.gossan.mq.it.data.system.TestService;

@RestController
@Scope(value = BeanDefinition.SCOPE_PROTOTYPE)
@RequestMapping("/api/test")
public class ControllerTest {

    @Autowired
    private TestService testService;

    @PostMapping(path = "/data")
    public DataDTO dataPost(@RequestBody DataDTO data) {
        return data;
    }

    @GetMapping(path = "/data")
    public DataDTO dataGet() {
        return new DataDTO();
    }

    @PostMapping(path = "/data/be-gossan")
    public DataDTO dataBeGossanPost(@RequestBody DataDTO data) {
        return testService.dataPost(data);
    }

    @GetMapping(path = "/data/be-gossan")
    public DataDTO dataBeGossanGet() {
        return testService.dataGet();
    }
}

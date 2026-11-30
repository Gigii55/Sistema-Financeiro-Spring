package com.ifpr.backend.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ifpr.backend.entity.CarteiraMembro;
import com.ifpr.backend.service.CarteiraMembroService;

@RestController
@RequestMapping("/carteira-membros")
public class CarteiraMembroController {

    @Autowired
    private CarteiraMembroService service;

    @GetMapping("/carteira/{carteiraId}")
    public List<CarteiraMembro> buscarMembrosDaCarteira(@PathVariable UUID carteiraId) {
        return service.buscarMembrosDaCarteira(carteiraId);
    }
}

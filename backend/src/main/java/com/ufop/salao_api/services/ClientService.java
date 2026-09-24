package com.ufop.salao_api.services;

import com.ufop.salao_api.entities.Client;
import com.ufop.salao_api.repositories.ClientRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class ClientService {

    @Autowired
    private ClientRepository clientRepository;

    public Client createClient(Client client) {
        return clientRepository.save(client);
    }

    Client findOrCreateClient(Client clientDto) {
        Client client = clientRepository.findByCellphoneNumber(clientDto.getCellphoneNumber());
        if (client == null) {
            return clientRepository.save(clientDto);
        }
        return client;
    }
}

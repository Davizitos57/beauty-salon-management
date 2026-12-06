package com.ufop.salao_api.services;

import com.ufop.salao_api.entities.Client;
import com.ufop.salao_api.repositories.ClientRepository;
import org.springframework.stereotype.Service;

@Service
public class ClientService {

    private final ClientRepository clientRepository;
    public ClientService(ClientRepository clientRepository) {
        this.clientRepository = clientRepository;
    }

    public Client createClient(Client client) {
        return clientRepository.save(client);
    }

    Client findOrCreateClient(Client clientDto) {
        String raw = clientDto.getCellphoneNumber();
        String digits = raw == null ? "" : raw.replaceAll("\\D", "");
        String normalized = digits.isEmpty() ? raw : digits;

        Client client = clientRepository.findByCellphoneNumber(normalized);
        if (client == null && raw != null && !raw.equals(normalized)) {
            client = clientRepository.findByCellphoneNumber(raw);
        }
        if (client == null) {
            clientDto.setCellphoneNumber(normalized);
            return clientRepository.save(clientDto);
        }
        return client;
    }
}

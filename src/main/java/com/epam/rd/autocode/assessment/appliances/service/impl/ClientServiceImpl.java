package com.epam.rd.autocode.assessment.appliances.service.impl;

import com.epam.rd.autocode.assessment.appliances.dto.ClientDto;
import com.epam.rd.autocode.assessment.appliances.dto.filter.ClientFilter;
import com.epam.rd.autocode.assessment.appliances.exception.EmailAlreadyExistsException;
import com.epam.rd.autocode.assessment.appliances.exception.ResourceInUseException;
import com.epam.rd.autocode.assessment.appliances.exception.ResourceNotFoundException;
import com.epam.rd.autocode.assessment.appliances.model.BlockedClient;
import com.epam.rd.autocode.assessment.appliances.model.Client;
import com.epam.rd.autocode.assessment.appliances.repository.BlockedClientRepository;
import com.epam.rd.autocode.assessment.appliances.repository.ClientRepository;
import com.epam.rd.autocode.assessment.appliances.repository.EmployeeRepository;
import com.epam.rd.autocode.assessment.appliances.repository.OrdersRepository;
import com.epam.rd.autocode.assessment.appliances.service.ClientService;
import com.epam.rd.autocode.assessment.appliances.service.SearchUtils;
import com.epam.rd.autocode.assessment.appliances.specification.ClientSpecifications;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ClientServiceImpl implements ClientService {

    private final ClientRepository clientRepository;
    private final EmployeeRepository employeeRepository;
    private final OrdersRepository ordersRepository;
    private final BlockedClientRepository blockedClientRepository;
    private final PasswordEncoder passwordEncoder;
    private final ModelMapper modelMapper;

    @Override
    public Page<ClientDto> search(String query, Pageable pageable) {
        Page<Client> page = clientRepository.search(SearchUtils.normalize(query), pageable);
        Set<Long> blockedIds = findBlockedIds(page.getContent());
        return page.map(client -> toDto(client, blockedIds.contains(client.getId())));
    }

    @Override
    public List<ClientDto> findAll() {
        List<Client> clients = clientRepository.findAll(Sort.by("name"));
        Set<Long> blockedIds = findBlockedIds(clients);
        return clients.stream()
                .map(client -> toDto(client, blockedIds.contains(client.getId())))
                .toList();
    }

    @Override
    public ClientDto findById(Long id) {
        Client client = getEntity(id);
        return toDto(client, blockedClientRepository.existsById(client.getId()));
    }

    @Override
    public ClientDto findByEmail(String email) {
        return clientRepository.findByEmail(email)
                .map(client -> toDto(client, blockedClientRepository.existsById(client.getId())))
                .orElseThrow(() -> ResourceNotFoundException.client(email));
    }

    @Override
    @Transactional
    public ClientDto register(ClientDto dto) {
        String email = dto.getEmail().trim();
        assertEmailFree(email, null);

        if (dto.getPassword() == null || dto.getPassword().isBlank()) {
            throw new IllegalArgumentException("Password is required for registration");
        }

        Client client = new Client();
        client.setName(dto.getName().trim());
        client.setEmail(email);
        client.setCard(dto.getCard().trim());
        client.setPassword(passwordEncoder.encode(dto.getPassword()));

        Client saved = clientRepository.save(client);
        log.info("Client registered: id={}, email={}", saved.getId(), saved.getEmail());

        return toDto(saved, false);
    }

    @Override
    @Transactional
    public ClientDto create(ClientDto dto) {
        String email = dto.getEmail().trim();
        assertEmailFree(email, null);
        if (dto.getPassword() == null || dto.getPassword().isBlank()) {
            throw new IllegalArgumentException("Password is required for a new client");
        }
        Client client = new Client();
        client.setName(dto.getName().trim());
        client.setEmail(email);
        client.setCard(dto.getCard().trim());
        client.setPassword(passwordEncoder.encode(dto.getPassword()));
        Client saved = clientRepository.save(client);
        log.info("Client created: id={}, email={}", saved.getId(), saved.getEmail());
        return toDto(saved, false);
    }

    @Override
    @Transactional
    public ClientDto update(Long id, ClientDto dto) {
        Client client = getEntity(id);
        String email = dto.getEmail().trim();
        assertEmailFree(email, id);
        client.setName(dto.getName().trim());
        client.setEmail(email);
        client.setCard(dto.getCard().trim());
        if (dto.getPassword() != null && !dto.getPassword().isBlank()) {
            client.setPassword(passwordEncoder.encode(dto.getPassword()));
            log.info("Password changed for client id={}", id);
        }
        log.info("Client updated: id={}", id);
        return toDto(clientRepository.save(client), blockedClientRepository.existsById(id));
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Client client = getEntity(id);
        if (ordersRepository.existsByClientId(id)) {
            log.warn("Refused to delete client id={}: has orders", id);
            throw ResourceInUseException.client();
        }
        blockedClientRepository.deleteById(id);
        clientRepository.delete(client);
        log.info("Client deleted: id={}", id);
    }

    @Override
    @Transactional
    public boolean toggleBlocked(Long id) {
        Client client = getEntity(id);
        if (blockedClientRepository.existsById(id)) {
            blockedClientRepository.deleteById(id);
            log.info("SECURITY: client unblocked id={}, email={}", id, client.getEmail());
            return false;
        }
        blockedClientRepository.save(new BlockedClient(id));
        log.info("SECURITY: client blocked id={}, email={}", id, client.getEmail());
        return true;
    }

    /** Emails are unique across clients AND employees, because login looks in both. */
    private void assertEmailFree(String email, Long ownId) {
        boolean takenByClient = ownId == null
                ? clientRepository.existsByEmailIgnoreCase(email)
                : clientRepository.existsByEmailIgnoreCaseAndIdNot(email, ownId);
        if (takenByClient || employeeRepository.existsByEmailIgnoreCase(email)) {
            throw new EmailAlreadyExistsException(email);
        }
    }

    private Client getEntity(Long id) {
        return clientRepository.findById(id).orElseThrow(() -> ResourceNotFoundException.client(id));
    }

    private Set<Long> findBlockedIds(List<Client> clients) {
        if (clients.isEmpty()) {
            return Set.of();
        }
        List<Long> ids = clients.stream().map(Client::getId).toList();
        return blockedClientRepository.findAllById(ids).stream()
                .map(BlockedClient::getClientId)
                .collect(Collectors.toSet());
    }

    private ClientDto toDto(Client client, boolean blocked) {
        ClientDto dto = modelMapper.map(client, ClientDto.class);
        dto.setBlocked(blocked);
        return dto;
    }

    @Override
    public Page<ClientDto> filter(ClientFilter filter, Pageable pageable) {
        Page<Client> page = clientRepository.findAll(ClientSpecifications.fromFilter(filter), pageable);
        Set<Long> blockedIds = findBlockedIds(page.getContent());
        return page.map(client -> toDto(client, blockedIds.contains(client.getId())));
    }
}
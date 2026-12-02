package com.dsc5003.fooddelivery.service;

import com.dsc5003.fooddelivery.mapper.AddressBookMapper;
import com.dsc5003.fooddelivery.model.entity.AddressBook;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AddressService {

    private final AddressBookMapper addressBookMapper;

    public AddressService(AddressBookMapper addressBookMapper) {
        this.addressBookMapper = addressBookMapper;
    }

    public List<AddressBook> list(Long userId) {
        return addressBookMapper.selectByUser(userId);
    }

    public AddressBook defaultAddress(Long userId) {
        return addressBookMapper.selectDefault(userId);
    }
}

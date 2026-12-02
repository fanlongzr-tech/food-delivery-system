package com.dsc5003.fooddelivery.service;

import com.dsc5003.fooddelivery.common.BusinessException;
import com.dsc5003.fooddelivery.common.ErrorCode;
import com.dsc5003.fooddelivery.mapper.AddressBookMapper;
import com.dsc5003.fooddelivery.mapper.UserMapper;
import com.dsc5003.fooddelivery.model.dto.AddressRequest;
import com.dsc5003.fooddelivery.model.entity.AddressBook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;

@Service
public class AddressService {

    private final AddressBookMapper addressBookMapper;
    private final UserMapper userMapper;
    private final TransactionTemplate transactionTemplate;

    public AddressService(AddressBookMapper addressBookMapper, UserMapper userMapper,
                          PlatformTransactionManager transactionManager) {
        this.addressBookMapper = addressBookMapper;
        this.userMapper = userMapper;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    public List<AddressBook> list(Long userId) {
        return addressBookMapper.selectByUser(userId);
    }

    public AddressBook defaultAddress(Long userId) {
        return addressBookMapper.selectDefault(userId);
    }

    /**
     * Serialized by the user row lock so two concurrent creates cannot both become the default.
     */
    public List<AddressBook> create(Long userId, AddressRequest request) {
        transactionTemplate.executeWithoutResult(status -> {
            lockUser(userId);
            boolean first = addressBookMapper.countByUser(userId) == 0;
            boolean makeDefault = first || Integer.valueOf(1).equals(request.isDefault());
            if (makeDefault) {
                addressBookMapper.clearDefault(userId);
            }
            AddressBook address = fromRequest(userId, request);
            address.setIsDefault(makeDefault ? 1 : 0);
            addressBookMapper.insert(address);
        });
        return list(userId);
    }

    public List<AddressBook> update(Long userId, Long id, AddressRequest request) {
        transactionTemplate.executeWithoutResult(status -> {
            lockUser(userId);
            AddressBook existing = addressBookMapper.selectByIdAndUser(id, userId);
            if (existing == null) {
                throw new BusinessException(ErrorCode.NOT_FOUND, "Address not found");
            }
            boolean makeDefault = Integer.valueOf(1).equals(request.isDefault());
            if (makeDefault) {
                addressBookMapper.clearDefault(userId);
            }
            AddressBook address = fromRequest(userId, request);
            address.setId(id);
            address.setIsDefault(makeDefault ? 1 : existing.getIsDefault());
            addressBookMapper.update(address);
        });
        return list(userId);
    }

    public List<AddressBook> delete(Long userId, Long id) {
        transactionTemplate.executeWithoutResult(status -> {
            lockUser(userId);
            AddressBook existing = addressBookMapper.selectByIdAndUser(id, userId);
            if (existing == null) {
                throw new BusinessException(ErrorCode.NOT_FOUND, "Address not found");
            }
            if (addressBookMapper.countOrdersUsingAddress(id) > 0) {
                throw new BusinessException(ErrorCode.INVALID_STATE,
                        "This address is referenced by an order and cannot be deleted");
            }
            addressBookMapper.deleteByIdAndUser(id, userId);
            if (Integer.valueOf(1).equals(existing.getIsDefault())) {
                AddressBook fallback = addressBookMapper.selectFirstByUser(userId);
                if (fallback != null) {
                    addressBookMapper.markDefault(fallback.getId(), userId);
                }
            }
        });
        return list(userId);
    }

    public List<AddressBook> setDefault(Long userId, Long id) {
        transactionTemplate.executeWithoutResult(status -> {
            lockUser(userId);
            AddressBook existing = addressBookMapper.selectByIdAndUser(id, userId);
            if (existing == null) {
                throw new BusinessException(ErrorCode.NOT_FOUND, "Address not found");
            }
            addressBookMapper.clearDefault(userId);
            addressBookMapper.markDefault(id, userId);
        });
        return list(userId);
    }

    private void lockUser(Long userId) {
        if (userMapper.lockById(userId) == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "User not found");
        }
    }

    private AddressBook fromRequest(Long userId, AddressRequest request) {
        AddressBook address = new AddressBook();
        address.setUserId(userId);
        address.setConsignee(request.consignee());
        address.setSex(request.sex() == null ? 1 : request.sex());
        address.setPhone(request.phone());
        address.setProvinceCode(request.provinceCode());
        address.setProvinceName(request.provinceName());
        address.setCityCode(request.cityCode());
        address.setCityName(request.cityName());
        address.setDistrictCode(request.districtCode());
        address.setDistrictName(request.districtName());
        address.setDetail(request.detail());
        address.setLabel(request.label());
        return address;
    }
}

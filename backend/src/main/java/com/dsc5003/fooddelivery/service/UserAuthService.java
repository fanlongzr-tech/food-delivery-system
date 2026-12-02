package com.dsc5003.fooddelivery.service;

import com.dsc5003.fooddelivery.auth.AuthUser;
import com.dsc5003.fooddelivery.auth.JwtService;
import com.dsc5003.fooddelivery.common.BusinessException;
import com.dsc5003.fooddelivery.common.ErrorCode;
import com.dsc5003.fooddelivery.mapper.UserMapper;
import com.dsc5003.fooddelivery.model.dto.UserLoginRequest;
import com.dsc5003.fooddelivery.model.entity.User;
import com.dsc5003.fooddelivery.model.vo.UserLoginVO;
import com.dsc5003.fooddelivery.model.vo.UserVO;
import org.springframework.stereotype.Service;

@Service
public class UserAuthService {

    private final UserMapper userMapper;
    private final JwtService jwtService;

    public UserAuthService(UserMapper userMapper, JwtService jwtService) {
        this.userMapper = userMapper;
        this.jwtService = jwtService;
    }

    /**
     * Development-only simulated login. Production replacement point: exchange a WeChat code for
     * openid and look it up through uk_user_openid (section 5.4).
     */
    public UserLoginVO login(UserLoginRequest request) {
        User user;
        if (request.userId() != null) {
            user = userMapper.selectById(request.userId());
        } else if (request.phone() != null && !request.phone().isBlank()) {
            user = userMapper.selectByPhone(request.phone().trim());
        } else {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "Provide userId or phone");
        }
        if (user == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "User not found");
        }
        String token = jwtService.createToken(user.getId(), AuthUser.ROLE_USER, null);
        return new UserLoginVO(token, AuthUser.ROLE_USER, toVo(user));
    }

    public UserVO me(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "User not found");
        }
        return toVo(user);
    }

    private UserVO toVo(User user) {
        return new UserVO(user.getId(), user.getName(), user.getPhone(), user.getAvatar());
    }
}

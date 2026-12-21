package com.comicvaultraiders.comicvaultraiders.service;

import com.comicvaultraiders.comicvaultraiders.entity.*;
import com.comicvaultraiders.comicvaultraiders.exception.UserAlreadyExistsException;
import com.comicvaultraiders.comicvaultraiders.repository.UserRepository;
import com.comicvaultraiders.comicvaultraiders.repository.UserXComicsRepo;
import com.comicvaultraiders.comicvaultraiders.util.EncryptionUtil;
import com.comicvaultraiders.comicvaultraiders.util.JwtUtil;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.security.GeneralSecurityException;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class UserService implements UserDetailsService {

    public UserService(UserRepository userRepository, UserXComicsRepo userXComicsRepo, AiRateLimitService aiRateLimitService, EncryptionUtil encryptionUtil, JwtUtil jwtUtils) {
        this.userRepository = userRepository;
        this.aiRateLimitService = aiRateLimitService;
        this.encryptionUtil = encryptionUtil;
        this.jwtUtils = jwtUtils;
    }

    private final UserRepository userRepository;
    private final AiRateLimitService aiRateLimitService;
    private final EncryptionUtil encryptionUtil;
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private final JwtUtil jwtUtils;

    @Transactional
    public User createUser(User user) {
        try{
            String encodedPassword = passwordEncoder.encode(user.getPassword());
            user.setPassword(encodedPassword);
            String encryptedUsername = encryptionUtil.encrypt(user.getUsername(), encryptionUtil.getSecretKeyString());
            user.setUsername(encryptedUsername);
            if(userRepository.findByUsername(encryptedUsername).isPresent()){
                throw new UserAlreadyExistsException("User already exists");
            }
            if(user.getEmail()!=null){
                String encryptedEmail = encryptionUtil.encrypt(user.getEmail(), encryptionUtil.getSecretKeyString());
                user.setEmail(encryptedEmail);
            }
            user.setConfirmed(false);
            user.setDeleted(false);
            user.setRegDate(ZonedDateTime.now(ZoneId.of("UTC")));
            UserRole appUserRole = new UserRole();
            appUserRole.setId(1L);
            appUserRole.setName("ROLE_APP_USER");
            user.setUserRole(appUserRole);

            User newUser = userRepository.save(user);
            aiRateLimitService.createAiRateLimit(new AiRateLimit(newUser.getId(), 0L));

            return newUser;
        } catch (GeneralSecurityException e) {
            throw new RuntimeException("Encryption failed", e);
        } catch (UserAlreadyExistsException e) {
            throw new RuntimeException(e);
        }
    }

    @Transactional
    public User login(User user) {
        try{
            String encData = encryptionUtil.encrypt(user.getUsername(), encryptionUtil.getSecretKeyString());
            Optional<User> checkUser = userRepository.findByUsername(encData);

            if(checkUser.isEmpty()){
                return null;
            }
            if(passwordEncoder.matches(user.getPassword(), checkUser.get().getPassword())){
                int updatedRows = userRepository.setLastLoginDateByUsername(encData, ZonedDateTime.now(ZoneId.of("UTC")));
                if(updatedRows>0){
                    return checkUser.get();
                }else{
                    throw new UsernameNotFoundException("User Not Found with username: " + user.getUsername());
                }
            }else{
                return null;
            }

        }catch(GeneralSecurityException e){
            throw new RuntimeException("Encryption failed", e);
        }
    }

    @Override
    public UserDetails loadUserByUsername(String username){
        Optional<User> user = userRepository.findByUsername(username);
        if(user.isPresent()){
            String role = user.get().getUserRole().getName();
            List<GrantedAuthority> authorities = List.of(new SimpleGrantedAuthority(role));

            return new org.springframework.security.core.userdetails.User(
                    user.get().getUsername(),
                    user.get().getPassword(),
                    authorities);
        }else{
            throw new UsernameNotFoundException("User Not Found with username: " + username);
        }
    }

    @Transactional
    public void deleteUser(Long id) {
        Optional<User> user = userRepository.findById(id);
        if(user.isPresent()){
            user.get().setDeleted(true);
            user.get().setDeleteDate(ZonedDateTime.now(ZoneId.of("UTC")));
            userRepository.save(user.get());
        }else {
            throw new UsernameNotFoundException("User not found");
        }
    }

    public Long getUserId(String token) {
        jwtUtils.validateJwtToken(token);
         return jwtUtils.getUserIdFromToken(token);
    }

    public Optional<User> getUserById(Long id) {
        return userRepository.findById(id);
    }

    public long getUserCountByLoginDateAfter(Long fromDay){
        ZonedDateTime dateAfter = ZonedDateTime.now(ZoneId.of("UTC")).minusDays(fromDay);
        return userRepository.countByLastLoginDateGreaterThan(dateAfter);
    }

}

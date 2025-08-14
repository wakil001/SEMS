package com.wsk.SEMS.Security;

import com.wsk.SEMS.Model.User;
import com.wsk.SEMS.Repo.UserRepo;
import org.springframework.dao.DataAccessException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class MyUserDetailService implements UserDetailsService {

    private final UserRepo userRepo;
    public MyUserDetailService(UserRepo userRepo){
        this.userRepo = userRepo;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {

        try{
            Optional<User> userOptional = Optional.of(userRepo.findByUsername(username));
            User user = userOptional.orElseThrow(() -> {
                return new UsernameNotFoundException("User not found: " + username);
            });
            return new UserPrincipal(user);
        }catch (DataAccessException ex){
            throw new UsernameNotFoundException("Failed to load user: " + username,ex);
        }
    }
}

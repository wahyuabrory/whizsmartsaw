package com.spk.service;

import com.spk.model.User;
import java.util.List;

/**
 *
 * @author Kidou Code
 */
public interface UserService {

    boolean isUserExists();
    boolean validateUsername(String username);
    User login(User user);
    
    void insertData(User model);
    void updateData(User model);
    void deleteData(int idUser);
    void resetAutoIncrement();
    
    User getUserById(int idUser);
    List<User> getData(int itemsPerPage, int currentPage);
    List<User> searchData(String keyword, int itemsPerPage, int currentPage);
    
    boolean validateOldPassword(String username, String oldPassword);
    boolean changePassword(String username, String oldPassword, String newPassword);
    
    int getTotalItems(String keyword);
}

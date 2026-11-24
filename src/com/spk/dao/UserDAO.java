package com.spk.dao;

import com.spk.config.DatabaseConnection;
import com.spk.model.User;
import com.spk.service.UserService;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import org.mindrot.jbcrypt.BCrypt;

/**
 *
 * @author Kidou Code
 */
public class UserDAO implements UserService{

    private final Connection conn;

    public UserDAO() {
        conn = DatabaseConnection.getConnection();
        if (conn == null) {
            throw new IllegalStateException("Database connection is not available.");
        }
    }
    
    @Override
    public boolean isUserExists() {
        PreparedStatement st = null;
        ResultSet rs = null;
        
        try {
            String sql = "SELECT COUNT(*) FROM user";
            st = conn.prepareStatement(sql);
            rs = st.executeQuery();
            
            if(rs.next()){
                return rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        
        return false;
    }

    @Override
    public boolean validateUsername(String username) {
        PreparedStatement st = null;
        ResultSet rs = null;
        boolean valid = false;
        
        try {
            String sql = "SELECT username FROM user WHERE username LIKE BINARY ?";
            st = conn.prepareStatement(sql);
            st.setString(1, username);
            rs = st.executeQuery();
            
            valid = !rs.next();
        } catch (SQLException e) {
            e.printStackTrace();
        }
        
        return valid;
    }
    
    @Override
    public User login(User user) {
        PreparedStatement st = null;
        ResultSet rs = null;
        String sql = "SELECT id_user, nama, email, username, password, role FROM user WHERE username=?";
        User modelUser = null;
        
        try {
            st = conn.prepareStatement(sql);
            st.setString(1, user.getUsername());
            rs = st.executeQuery();
            
            if(rs.next()){
                String hashedPassword = rs.getString("password");
                
                if(BCrypt.checkpw(user.getPassword(), hashedPassword)){
                    modelUser = new User();
                    modelUser.setIdUser(rs.getInt("id_user"));
                    modelUser.setNama(rs.getString("nama"));
                    modelUser.setEmail(rs.getString("email"));
                    modelUser.setUsername(rs.getString("username"));
                    modelUser.setRole(rs.getString("role"));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        
        return modelUser;
    }

    @Override
    public void insertData(User model) {
        PreparedStatement st = null;
        
        try {
            String sql = "INSERT INTO user(nama, email, username, password, role) VALUES (?,?,?,?,?)";
            st = conn.prepareStatement(sql);
            
            st.setString(1, model.getNama());
            st.setString(2, model.getEmail());
            st.setString(3, model.getUsername());
            st.setString(4, BCrypt.hashpw(model.getPassword(), BCrypt.gensalt()));
            st.setString(5, model.getRole());
            
            st.executeUpdate();
            
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
    
    @Override
    public void updateData(User model) {
        PreparedStatement st = null;
        try {
            String sql = "UPDATE user SET nama=?, email=?, username=?, role=? WHERE id_user=?";
            
            st = conn.prepareStatement(sql);
            st.setString    (1, model.getNama());
            st.setString    (2, model.getEmail());
            st.setString    (3, model.getUsername());
            st.setString    (4, model.getRole());
            st.setInt       (5, model.getIdUser());
            
            st.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
    
    @Override
    public void deleteData(int idUser) {
        PreparedStatement st = null;
        
        try {
            String sql = "DELETE FROM user WHERE id_user=?";
            st = conn.prepareStatement(sql);
            
            st.setInt(1, idUser);
            
            st.executeUpdate();
            st.close();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
    
    @Override
    public void resetAutoIncrement() {
        PreparedStatement st = null;
        
        try {
            String sql = "ALTER TABLE user AUTO_INCREMENT = 1;";
            st = conn.prepareStatement(sql);
            st.executeUpdate();
            st.close();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
    
    @Override
    public User getUserById(int idUser) {
        PreparedStatement st = null;
        ResultSet rs = null;
        User user = null;
        String sql ="SELECT id_user, nama, email, username, role FROM user WHERE id_user = ?";
        
        try {
            st = conn.prepareStatement(sql);
            st.setInt(1, idUser);
            rs = st.executeQuery();
            while(rs.next()){
                user = new User();
                user.setIdUser      (rs.getInt("id_user"));
                user.setNama        (rs.getString("nama"));
                user.setEmail       (rs.getString("email"));
                user.setUsername    (rs.getString("username"));
                user.setRole        (rs.getString("role"));
                                
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return user;
    }

    @Override
    public List<User> getData(int itemsPerPage, int currentPage) {
        PreparedStatement st = null;
        ResultSet rs = null;
        List<User> list = new ArrayList();
        String sql ="SELECT id_user, nama, email, username, role "
                + "FROM user "
                + "LIMIT ? OFFSET ?";
        
        try {
            st = conn.prepareStatement(sql);
            st.setInt(1, itemsPerPage);
            st.setInt(2, (currentPage - 1) * itemsPerPage);
            rs = st.executeQuery();
            while(rs.next()){
                User model = new User();
                model.setIdUser     (rs.getInt("id_user"));
                model.setNama       (rs.getString("nama"));
                model.setEmail      (rs.getString("email"));
                model.setUsername   (rs.getString("username"));
                model.setRole       (rs.getString("role"));
                
                list.add(model);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }
    
    @Override
    public List<User> searchData(String keyword, int itemsPerPage, int currentPage) {
        PreparedStatement st = null;
        ResultSet rs = null;
        List<User> list = new ArrayList();
        String sql ="SELECT id_user, nama, email, username, role "
                + "FROM user "
                + "WHERE id_user LIKE ? OR "
                + "nama LIKE ? OR "
                + "email LIKE ? OR "
                + "username LIKE ? OR "
                + "role LIKE ? "
                + "LIMIT ? OFFSET ?";
        
        try {
            st = conn.prepareStatement(sql);
            
            st.setString(1, "%" + keyword + "%");
            st.setString(2, "%" + keyword + "%");
            st.setString(3, "%" + keyword + "%");
            st.setString(4, "%" + keyword + "%");
            st.setString(5, "%" + keyword + "%");
            st.setInt(6, itemsPerPage);
            st.setInt(7, (currentPage - 1) * itemsPerPage);
            rs = st.executeQuery();
            while(rs.next()){
                User model = new User();
                model.setIdUser      (rs.getInt("id_user"));
                model.setNama        (rs.getString("nama"));
                model.setEmail       (rs.getString("email"));
                model.setUsername    (rs.getString("username"));
                model.setRole        (rs.getString("role"));
                
                list.add(model);
            }
            rs.close();
            st.close();
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }
   

    @Override
    public boolean validateOldPassword(String username, String oldPassword) {
        PreparedStatement st = null;
        ResultSet rs = null;
        String sql = "SELECT password FROM user WHERE username = ?";

        try {
            st = conn.prepareStatement(sql);
            st.setString(1, username);
            rs = st.executeQuery();

            if (rs.next()) {
                String hashedPassword = rs.getString("password");
                return BCrypt.checkpw(oldPassword, hashedPassword);
            } else {
                return false;
            }
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }
    
    @Override
    public boolean changePassword(String username, String oldPassword, String newPassword) {
        PreparedStatement st = null;
        PreparedStatement stUpdate = null;
        ResultSet rs = null;
        String sql = "SELECT password FROM user WHERE username = ?";

        try {
            st = conn.prepareStatement(sql);
            st.setString(1, username);
            rs = st.executeQuery();

            if (rs.next()) {
                String hashedPassword = rs.getString("password");
                if (BCrypt.checkpw(oldPassword, hashedPassword)) {
                    String hashedNewPassword = BCrypt.hashpw(newPassword, BCrypt.gensalt());
                    String sqlUpdate = "UPDATE user SET password = ? WHERE username = ?";
                    stUpdate = conn.prepareStatement(sqlUpdate);
                    stUpdate.setString(1, hashedNewPassword);
                    stUpdate.setString(2, username);
                    int result = stUpdate.executeUpdate();
                    return result > 0;
                } else {
                    return false;
                }
            } else {
                return false;
            }
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }
    
    @Override
    public int getTotalItems(String keyword) {
        PreparedStatement st = null;
        ResultSet rs = null;
        String sql = "SELECT COUNT(*) AS total "
                + "FROM user "
                + "WHERE nama LIKE ? OR email LIKE ? OR username LIKE ? OR role LIKE ?";

        try {
            st = conn.prepareStatement(sql);
            st.setString(1, "%" + keyword + "%");
            st.setString(2, "%" + keyword + "%");
            st.setString(3, "%" + keyword + "%");
            st.setString(4, "%" + keyword + "%");
            rs = st.executeQuery();

            if (rs.next()) {
                return rs.getInt("total");
            } else {
                return 0;
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
            return 0;
        }
    }
    
}

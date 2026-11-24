package com.spk.dao;

import com.spk.config.DatabaseConnection;
import com.spk.model.Kriteria;
import com.spk.model.SubKriteria;
import com.spk.service.SubKriteriaService;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class SubKriteriaDAO implements SubKriteriaService{

    private final Connection conn;

    public SubKriteriaDAO() {
        conn = DatabaseConnection.getConnection();
        if (conn == null) {
            throw new IllegalStateException("Database connection is not available.");
        }
    }

    @Override
    public void insertData(SubKriteria model) {
        PreparedStatement st = null;
        
        try {
            String sql = "INSERT INTO sub_kriteria(id_kriteria, nama_sub_kriteria, nilai) VALUES (?,?,?)";
            st = conn.prepareStatement(sql);
            
            st.setInt(1, model.getKriteria().getIdKriteria());
            st.setString(2, model.getNamaSubKriteria());
            st.setDouble(3, model.getNilai());
            
            st.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    @Override
    public void updateData(SubKriteria model) {
        PreparedStatement st = null;
        
        try {
            String sql = "UPDATE sub_kriteria SET id_kriteria=?, nama_sub_kriteria=?, nilai=? WHERE id_sub_kriteria=?";
            st = conn.prepareStatement(sql);
            
            st.setInt(1, model.getKriteria().getIdKriteria());
            st.setString(2, model.getNamaSubKriteria());
            st.setDouble(3, model.getNilai());
            st.setInt(4, model.getIdSubKriteria());
            
            st.executeUpdate();
            st.close();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    @Override
    public void deleteData(int idSubKriteria) {
        PreparedStatement st = null;
        
        try {
            String sql = "DELETE FROM sub_kriteria WHERE id_sub_kriteria=?";
            st = conn.prepareStatement(sql);
            
            st.setInt(1, idSubKriteria);
            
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
            String sql = "ALTER TABLE sub_kriteria AUTO_INCREMENT = 1;";
            st = conn.prepareStatement(sql);
            st.executeUpdate();
            st.close();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
    
    @Override
    public List<SubKriteria> getData(int itemsPerPage, int currentPage) {
        PreparedStatement st = null;
        ResultSet rs = null;
        List<SubKriteria> list = new ArrayList<>();
        
        try {
            String sql = "SELECT sk.id_sub_kriteria, k.id_kriteria, k.nama_kriteria, sk.nama_sub_kriteria, sk.nilai\n" +
                    "FROM sub_kriteria sk\n" +
                    "JOIN kriteria k ON k.id_kriteria = sk.id_kriteria " +
                    "LIMIT ? OFFSET ?";
            st = conn.prepareStatement(sql);
            st.setInt(1, itemsPerPage);
            st.setInt(2, (currentPage - 1) * itemsPerPage);
            rs = st.executeQuery();
            
            while (rs.next()) {
                SubKriteria modelSubKriteria = new SubKriteria();
                modelSubKriteria.setIdSubKriteria(rs.getInt("id_sub_kriteria"));
                modelSubKriteria.setNamaSubKriteria(rs.getString("nama_sub_kriteria"));
                modelSubKriteria.setNilai(rs.getDouble("nilai"));
                
                Kriteria modelKriteria = new Kriteria();
                modelKriteria.setIdKriteria(rs.getInt("id_kriteria"));
                modelKriteria.setNamaKriteria(rs.getString("nama_kriteria"));
                
                modelSubKriteria.setKriteria(modelKriteria);
                list.add(modelSubKriteria);
            }
            rs.close();
            st.close();
        } catch (SQLException e) {
            e.printStackTrace();
        }
        
        return list;
    }

    @Override
    public List<SubKriteria> searchData(String keyword, int itemsPerPage, int currentPage) {
        PreparedStatement st = null;
        ResultSet rs = null;
        List<SubKriteria> list = new ArrayList<>();
        
        try {
            String sql = "SELECT sk.id_sub_kriteria, k.id_kriteria, k.nama_kriteria, sk.nama_sub_kriteria, sk.nilai\n" +
                        "FROM sub_kriteria sk\n" +
                        "JOIN kriteria k ON k.id_kriteria = sk.id_kriteria "
                    + "WHERE k.nama_kriteria LIKE ? OR sk.nama_sub_kriteria LIKE ? OR sk.nilai LIKE ? " +
                    "LIMIT ? OFFSET ?";
            st = conn.prepareStatement(sql);
            st.setString(1, "%" + keyword + "%");
            st.setString(2, "%" + keyword + "%");
            st.setString(3, "%" + keyword + "%");
            st.setInt(4, itemsPerPage);
            st.setInt(5, (currentPage - 1) * itemsPerPage);
            rs = st.executeQuery();
            
            while (rs.next()) {
                SubKriteria modelSubKriteria = new SubKriteria();
                modelSubKriteria.setIdSubKriteria(rs.getInt("id_sub_kriteria"));
                modelSubKriteria.setNamaSubKriteria(rs.getString("nama_sub_kriteria"));
                modelSubKriteria.setNilai(rs.getDouble("nilai"));
                
                Kriteria modelKriteria = new Kriteria();
                modelKriteria.setIdKriteria(rs.getInt("id_kriteria"));
                modelKriteria.setNamaKriteria(rs.getString("nama_kriteria"));
                
                modelSubKriteria.setKriteria(modelKriteria);
                list.add(modelSubKriteria);
            }
            rs.close();
            st.close();
        } catch (SQLException e) {
            e.printStackTrace();
        }
        
        return list;
    }

    @Override
    public boolean validasiNamaSubKriteria(SubKriteria model) {
        PreparedStatement st = null;
        ResultSet rs = null;
        boolean valid = false;
        
        try {
            String sql = "SELECT nama_sub_kriteria FROM sub_kriteria WHERE nama_sub_kriteria LIKE BINARY ?";
            st = conn.prepareStatement(sql);
            st.setString(1, model.getNamaSubKriteria());
            rs = st.executeQuery();
            
            valid = !rs.next();
        } catch (SQLException e) {
            e.printStackTrace();
        }
        
        return valid;
    }
    
    @Override
    public int getTotalItems(String keyword) {
        PreparedStatement st = null;
        ResultSet rs = null;
        String sql = "SELECT COUNT(*) AS total "
                + "FROM sub_kriteria sk " +
                "JOIN kriteria k ON k.id_kriteria = sk.id_kriteria "
                + "WHERE k.nama_kriteria LIKE ? OR sk.nama_sub_kriteria LIKE ? OR sk.nilai LIKE ? ";

        try {
            st = conn.prepareStatement(sql);
            st.setString(1, "%" + keyword + "%");
            st.setString(2, "%" + keyword + "%");
            st.setString(3, "%" + keyword + "%");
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

    @Override
    public List<SubKriteria> getByKriteria(int idKriteria) {

        PreparedStatement st = null;
        ResultSet rs = null;
        List<SubKriteria> list = new ArrayList<>();

        try {

            String sql = "SELECT sk.id_sub_kriteria, "
                       + "sk.nama_sub_kriteria, "
                       + "sk.nilai, "
                       + "k.id_kriteria, "
                       + "k.nama_kriteria "
                       + "FROM sub_kriteria sk "
                       + "JOIN kriteria k "
                       + "ON k.id_kriteria = sk.id_kriteria "
                       + "WHERE sk.id_kriteria = ? "
                       + "ORDER BY sk.nilai DESC";

            st = conn.prepareStatement(sql);
            st.setInt(1, idKriteria);

            rs = st.executeQuery();

            while (rs.next()) {

                SubKriteria sub = new SubKriteria();

                sub.setIdSubKriteria(rs.getInt("id_sub_kriteria"));
                sub.setNamaSubKriteria(rs.getString("nama_sub_kriteria"));
                sub.setNilai(rs.getDouble("nilai"));

                Kriteria kriteria = new Kriteria();

                kriteria.setIdKriteria(rs.getInt("id_kriteria"));
                kriteria.setNamaKriteria(rs.getString("nama_kriteria"));

                sub.setKriteria(kriteria);

                list.add(sub);

            }

            rs.close();
            st.close();

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return list;

    }
    
}

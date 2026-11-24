package com.spk.dao;

import com.spk.config.DatabaseConnection;
import com.spk.model.Kriteria;
import com.spk.service.KriteriaService;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class KriteriaDAO implements KriteriaService{

    private final Connection conn;

    public KriteriaDAO() {
        conn = DatabaseConnection.getConnection();
        if (conn == null) {
            throw new IllegalStateException("Database connection is not available.");
        }
    }

    @Override
    public void insertData(Kriteria model) {
        PreparedStatement st = null;
        
        try {
            String sql = "INSERT INTO kriteria(kode_kriteria, nama_kriteria, bobot, sifat) VALUES (?,?,?,?)";
            st = conn.prepareStatement(sql);
            
            st.setString(1, model.getKodeKriteria());
            st.setString(2, model.getNamaKriteria());
            st.setDouble(3, model.getBobot());
            st.setString(4, model.getSifat());
            
            st.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    @Override
    public void updateData(Kriteria model) {
        PreparedStatement st = null;
        
        try {
            String sql = "UPDATE kriteria SET nama_kriteria=?, bobot=?, sifat=? WHERE id_kriteria=?";
            st = conn.prepareStatement(sql);
            
            st.setString(1, model.getNamaKriteria());
            st.setDouble(2, model.getBobot());
            st.setString(3, model.getSifat());
            st.setInt(4, model.getIdKriteria());
            
            st.executeUpdate();
            st.close();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    @Override
    public void deleteData(int idKriteria) {
        PreparedStatement st = null;
        
        try {
            String sql = "DELETE FROM kriteria WHERE id_kriteria=?";
            st = conn.prepareStatement(sql);
            
            st.setInt(1, idKriteria);
            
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
            String sql = "ALTER TABLE kriteria AUTO_INCREMENT = 1;";
            st = conn.prepareStatement(sql);
            st.executeUpdate();
            st.close();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
    
    @Override
    public List<Kriteria> getData(int itemsPerPage, int currentPage) {
        PreparedStatement st = null;
        ResultSet rs = null;
        List<Kriteria> list = new ArrayList<>();
        
        try {
            String sql = "SELECT id_kriteria, kode_kriteria, nama_kriteria, bobot, sifat " +
                    "FROM kriteria " +
                    "LIMIT ? OFFSET ?";
            st = conn.prepareStatement(sql);
            st.setInt(1, itemsPerPage);
            st.setInt(2, (currentPage - 1) * itemsPerPage);
            rs = st.executeQuery();
            
            while (rs.next()) {
                Kriteria modelKriteria = new Kriteria();
                modelKriteria.setIdKriteria(rs.getInt("id_kriteria"));
                modelKriteria.setKodeKriteria(rs.getString("kode_kriteria"));
                modelKriteria.setNamaKriteria(rs.getString("nama_kriteria"));
                modelKriteria.setBobot(rs.getDouble("bobot"));
                modelKriteria.setSifat(rs.getString("sifat"));
                
                list.add(modelKriteria);
            }
            rs.close();
            st.close();
        } catch (SQLException e) {
            e.printStackTrace();
        }
        
        return list;
    }

    @Override
    public List<Kriteria> searchData(String keyword, int itemsPerPage, int currentPage) {
        PreparedStatement st = null;
        ResultSet rs = null;
        List<Kriteria> list = new ArrayList<>();
        
        try {
            String sql = "SELECT id_kriteria, kode_kriteria, nama_kriteria, bobot, sifat FROM kriteria "
                    + "WHERE kode_kriteria LIKE ? OR nama_kriteria LIKE ? OR bobot LIKE ? OR sifat LIKE ? " +
                    "LIMIT ? OFFSET ?";
            st = conn.prepareStatement(sql);
            st.setString(1, "%" + keyword + "%");
            st.setString(2, "%" + keyword + "%");
            st.setString(3, "%" + keyword + "%");
            st.setString(4, "%" + keyword + "%");
            st.setInt(5, itemsPerPage);
            st.setInt(6, (currentPage - 1) * itemsPerPage);
            rs = st.executeQuery();
            
            while (rs.next()) {
                Kriteria modelKriteria = new Kriteria();
                modelKriteria.setIdKriteria(rs.getInt("id_kriteria"));
                modelKriteria.setKodeKriteria(rs.getString("kode_kriteria"));
                modelKriteria.setNamaKriteria(rs.getString("nama_kriteria"));
                modelKriteria.setBobot(rs.getDouble("bobot"));
                modelKriteria.setSifat(rs.getString("sifat"));
                
                list.add(modelKriteria);
            }
            rs.close();
            st.close();
        } catch (SQLException e) {
            e.printStackTrace();
        }
        
        return list;
    }

    @Override
    public String generateKodeKriteria() {
        PreparedStatement st = null;
        ResultSet rs = null;
        String urutan = null;

        try {
            String sql = "SELECT kode_kriteria FROM kriteria "
                       + "ORDER BY CAST(SUBSTRING(kode_kriteria,2) AS UNSIGNED) DESC LIMIT 1";

            st = conn.prepareStatement(sql);
            rs = st.executeQuery();

            int nomor;
            if (rs.next()) {
                String lastKode = rs.getString("kode_kriteria");
                nomor = Integer.parseInt(lastKode.substring(1)) + 1;
            } else {
                nomor = 1;
            }

            urutan = "C" + nomor;

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return urutan;
    }

    @Override
    public boolean validasiNamaKriteria(Kriteria model) {
        PreparedStatement st = null;
        ResultSet rs = null;
        boolean valid = false;
        
        try {
            String sql = "SELECT nama_kriteria FROM kriteria WHERE nama_kriteria LIKE BINARY ?";
            st = conn.prepareStatement(sql);
            st.setString(1, model.getNamaKriteria());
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
                + "FROM kriteria "
                + "WHERE kode_kriteria LIKE ? OR nama_kriteria LIKE ? OR bobot LIKE ? OR sifat LIKE ? ";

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

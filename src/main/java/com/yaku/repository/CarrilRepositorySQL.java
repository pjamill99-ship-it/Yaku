package com.yaku.repository;

import com.yaku.db.ConexionDB;
import com.yaku.model.AsignacionCarril;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/** Implementacion JDBC (H2) del repositorio de carriles. */
public class CarrilRepositorySQL implements ICarrilRepository {

    private Connection conexion() throws SQLException {
        return ConexionDB.getInstancia().getConexion();
    }

    @Override
    public void guardar(AsignacionCarril a) {
        String sql = "INSERT INTO carriles (dia, turno, estudiante_id) VALUES (?, ?, ?)";
        try (PreparedStatement ps = conexion().prepareStatement(sql)) {
            ps.setInt(1, a.dia());
            ps.setInt(2, a.turno());
            ps.setString(3, a.estudianteId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RepositorioException("No se pudo guardar la reserva del carril", e);
        }
    }

    @Override
    public void eliminar(int dia, int turno) {
        String sql = "DELETE FROM carriles WHERE dia = ? AND turno = ?";
        try (PreparedStatement ps = conexion().prepareStatement(sql)) {
            ps.setInt(1, dia);
            ps.setInt(2, turno);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RepositorioException("No se pudo liberar el carril", e);
        }
    }

    @Override
    public List<AsignacionCarril> listarTodas() {
        List<AsignacionCarril> lista = new ArrayList<>();
        String sql = "SELECT dia, turno, estudiante_id FROM carriles";
        try (Statement st = conexion().createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                lista.add(new AsignacionCarril(rs.getInt("dia"), rs.getInt("turno"),
                        rs.getString("estudiante_id")));
            }
        } catch (SQLException e) {
            throw new RepositorioException("No se pudo listar los carriles", e);
        }
        return lista;
    }

    @Override
    public int contarPorEstudiante(String estudianteId) {
        String sql = "SELECT COUNT(*) FROM carriles WHERE estudiante_id = ?";
        try (PreparedStatement ps = conexion().prepareStatement(sql)) {
            ps.setString(1, estudianteId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw new RepositorioException("No se pudo contar los carriles del estudiante", e);
        }
    }
}

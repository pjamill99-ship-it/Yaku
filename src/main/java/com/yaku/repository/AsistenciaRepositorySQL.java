package com.yaku.repository;

import com.yaku.db.ConexionDB;
import com.yaku.model.RegistroAsistencia;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Implementacion del repositorio de asistencias sobre H2 (JDBC).
 * Solo persistencia: ni reglas de negocio ni mensajes por consola.
 */
public class AsistenciaRepositorySQL implements IAsistenciaRepository {

    private Connection conexion() throws SQLException {
        return ConexionDB.getInstancia().getConexion();
    }

    @Override
    public void guardar(RegistroAsistencia a) {
        String sql = "INSERT INTO asistencias (estudiante_id, fecha, hora) VALUES (?, ?, ?)";
        try (PreparedStatement ps = conexion().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, a.getEstudianteId());
            ps.setDate(2, Date.valueOf(a.getFecha()));
            ps.setTime(3, Time.valueOf(a.getHora()));
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    a.setId(keys.getInt(1));
                }
            }
        } catch (SQLException e) {
            throw new RepositorioException("No se pudo guardar la asistencia", e);
        }
    }

    @Override
    public void eliminar(int id) {
        try (PreparedStatement ps = conexion().prepareStatement("DELETE FROM asistencias WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RepositorioException("No se pudo anular la asistencia", e);
        }
    }

    @Override
    public List<RegistroAsistencia> listarPorFecha(LocalDate fecha) {
        List<RegistroAsistencia> lista = new ArrayList<>();
        String sql = "SELECT * FROM asistencias WHERE fecha = ? ORDER BY id";
        try (PreparedStatement ps = conexion().prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(fecha));
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                lista.add(mapear(rs));
            }
        } catch (SQLException e) {
            throw new RepositorioException("No se pudo consultar las asistencias", e);
        }
        return lista;
    }

    @Override
    public List<RegistroAsistencia> listarPorEstudiante(String estudianteId) {
        List<RegistroAsistencia> lista = new ArrayList<>();
        String sql = "SELECT * FROM asistencias WHERE estudiante_id = ? ORDER BY fecha, hora, id";
        try (PreparedStatement ps = conexion().prepareStatement(sql)) {
            ps.setString(1, estudianteId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                lista.add(mapear(rs));
            }
        } catch (SQLException e) {
            throw new RepositorioException("No se pudo consultar el historial de asistencias", e);
        }
        return lista;
    }

    @Override
    public int contarPorEstudiante(String estudianteId) {
        String sql = "SELECT COUNT(*) FROM asistencias WHERE estudiante_id = ?";
        try (PreparedStatement ps = conexion().prepareStatement(sql)) {
            ps.setString(1, estudianteId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw new RepositorioException("No se pudo contar las asistencias", e);
        }
    }

    private RegistroAsistencia mapear(ResultSet rs) throws SQLException {
        return new RegistroAsistencia(
                rs.getInt("id"),
                rs.getString("estudiante_id"),
                rs.getDate("fecha").toLocalDate(),
                rs.getTime("hora").toLocalTime());
    }
}

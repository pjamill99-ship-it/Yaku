package com.yaku.repository;

import com.yaku.db.ConexionDB;
import com.yaku.model.Programa;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

/** Repositorio del arbol de programas sobre H2 (JDBC). Solo persistencia. */
public class ProgramaRepositorySQL implements IProgramaRepository {

    private Connection conexion() throws SQLException {
        return ConexionDB.getInstancia().getConexion();
    }

    @Override
    public List<Programa> listarTodos() {
        List<Programa> lista = new ArrayList<>();
        try (Statement st = conexion().createStatement();
             ResultSet rs = st.executeQuery("SELECT * FROM programas ORDER BY id")) {
            while (rs.next()) {
                int padre = rs.getInt("padre_id");
                Integer padreId = rs.wasNull() ? null : padre;
                lista.add(new Programa(rs.getInt("id"), rs.getString("nombre"), padreId, rs.getString("lado")));
            }
        } catch (SQLException e) {
            throw new RepositorioException("No se pudo leer los programas", e);
        }
        return lista;
    }

    @Override
    public int guardar(String nombre, Integer padreId, String lado) {
        String sql = "INSERT INTO programas (nombre, padre_id, lado) VALUES (?, ?, ?)";
        try (PreparedStatement ps = conexion().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, nombre);
            ps.setObject(2, padreId, Types.INTEGER);
            ps.setString(3, lado);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
            throw new RepositorioException("No se obtuvo el id del programa", null);
        } catch (SQLException e) {
            throw new RepositorioException("No se pudo guardar el programa", e);
        }
    }

    @Override
    public void eliminar(int id) {
        try (PreparedStatement ps = conexion().prepareStatement("DELETE FROM programas WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RepositorioException("No se pudo eliminar el programa", e);
        }
    }
}

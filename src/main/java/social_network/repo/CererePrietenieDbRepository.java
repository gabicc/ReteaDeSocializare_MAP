package social_network.repo;

import social_network.domain.CererePrietenie;
import social_network.domain.StatusEnum;
import social_network.domain.User;
import social_network.domain.validators.Validator;
import social_network.exceptions.ApplicationFailureException;
import social_network.exceptions.RepoException;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Properties;

public class CererePrietenieDbRepository implements Repository<Long, CererePrietenie>{
    private Validator<CererePrietenie> val;
    private Connection connection;
    private Properties props;

    public CererePrietenieDbRepository(Validator<CererePrietenie> val, Properties props) {
        this.val = val;
        this.props = props;
        try {
            this.connection = DriverManager.getConnection(
                    props.getProperty("db.url"),
                    props.getProperty("db.user"),
                    props.getProperty("db.password")
            );
        } catch (SQLException e) {
            throw new ApplicationFailureException("Unable to connect to database", e);
        }
    }

    public CererePrietenie fromRow(ResultSet row) throws SQLException {
        CererePrietenie cp = new CererePrietenie(row.getLong("id"), row.getLong("from_id"), row.getLong("to_id"), StatusEnum.valueOf(row.getString("status")), row.getTimestamp("date").toLocalDateTime());
        cp.setId(row.getLong("id"));
        return cp;
    }

    @Override
    public Optional<CererePrietenie> findOne(Long id) {
        if(id == null) {
            throw new IllegalArgumentException("Id nu poate fi null");
        }
        String sql = "SELECT id, from_id, to_id, status, date FROM friend_requests WHERE id = ?";
        try{
            PreparedStatement statement = connection.prepareStatement(sql); {
                statement.setLong(1, id);
                ResultSet resSet = statement.executeQuery();
                return resSet.next() ? Optional.of(fromRow(resSet)) : Optional.empty();
            }
        } catch (SQLException e){
            throw new RepoException("Eroare la cautarea cererii" + e.getCause());
        }
    }

    @Override
    public Iterable<CererePrietenie> findAll() {
        List<CererePrietenie> requestsList = new ArrayList<>();
        String sql = "SELECT id, from_id, to_id, status, date FROM friend_requests ORDER BY id";
        try{
            PreparedStatement statement = connection.prepareStatement(sql);{
                ResultSet resSet = statement.executeQuery();
                while(resSet.next()) {
                    requestsList.add(fromRow(resSet));
                }
                return requestsList;
            }
        } catch (SQLException e) {
            throw new RepoException("Eroare la gasirea tuturor cererilor" + e.getCause());
        }
    }

    public Iterable<CererePrietenie> findAllById(Long userId) {
        List<CererePrietenie> requestsList = new ArrayList<>();
        String sql = "SELECT id, from_id, to_id, status, date " +
                "FROM friend_requests " +
                "WHERE from_id = ? OR to_id = ? " +
                "ORDER BY id";
        try {
            PreparedStatement statement = connection.prepareStatement(sql);
            {
                statement.setLong(1, userId);
                statement.setLong(2, userId);

                ResultSet resSet = statement.executeQuery();
                while (resSet.next()) {
                    requestsList.add(fromRow(resSet));
                }
                return requestsList;
            }
        } catch (SQLException e) {
            throw new RepoException("Eroare la gasirea tuturor cererilor" + e.getCause());
        }
    }

    public Iterable<CererePrietenie> findAllByIdWithInterval(Long userId, LocalDateTime from, LocalDateTime to) {
        List<CererePrietenie> requestsList = new ArrayList<>();
        String sql = "SELECT id, from_id, to_id, status, date " +
                "FROM friend_requests " +
                "WHERE (from_id = ? OR to_id = ?) AND date >= ? AND date <= ? " +
                "ORDER BY id";
        try{
            PreparedStatement statement = connection.prepareStatement(sql);{
                statement.setLong(1, userId);
                statement.setLong(2, userId);
                statement.setTimestamp(3, Timestamp.valueOf(from));
                statement.setTimestamp(4, Timestamp.valueOf(to));

                ResultSet resSet = statement.executeQuery();
                while(resSet.next()) {
                    requestsList.add(fromRow(resSet));
                }
                return requestsList;
            }
        } catch (SQLException e) {
            throw new RepoException("Eroare la gasirea tuturor cererilor" + e.getCause());
        }
    }

    @Override
    public Optional<CererePrietenie> save(CererePrietenie entity) {
        if(entity == null) {
            throw new IllegalArgumentException("Entity nu poate fi null");
        }
        if(entity.getFrom().equals(entity.getTo())) {
            throw new IllegalArgumentException("Cererea de prietenie nu poate fi trimisa de un utilizator catre el insusi");
        }
        if(entity.getStatus() != StatusEnum.PENDING) {
            throw new IllegalArgumentException("Cererea de prietenie noua trebuie sa fie in starea PENDING");
        }

        val.validate(entity);
        String sql = "INSERT INTO friend_requests (from_id, to_id, status, date) VALUES (?, ?, ?, ?) RETURNING id";
        try{
            PreparedStatement statement = connection.prepareStatement(sql);
            statement.setLong(1, entity.getFrom());
            statement.setLong(2, entity.getTo());
            statement.setString(3, entity.getStatus().toString());
            statement.setTimestamp(4, Timestamp.valueOf(entity.getDate()));

            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    throw new RepoException("Nu s-a întors ID-ul cererii salvate");
                }
                entity.setId(result.getLong("id"));
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new RepoException("Eroare la adaugare cerere" + e.getMessage(), e);
        }
    }

    @Override
    public Optional<CererePrietenie> delete(Long id) {
        if(id == null) {
            throw new IllegalArgumentException("Id nu poate fi null");
        }
        String sql = "DELETE FROM friend_requests WHERE id = ? RETURNING id, from_id, to_id, status, date";
        try{
            PreparedStatement statement = connection.prepareStatement(sql);
            statement.setLong(1, id);
            ResultSet resSet = statement.executeQuery();
            return resSet.next() ? Optional.of(fromRow(resSet)) : Optional.empty();
        } catch (SQLException e) {
            throw new RepoException("Eroare la delete cerere" + e.getCause());
        }
    }

    @Override
    public Optional<CererePrietenie> update(CererePrietenie entity) {
        if(entity == null) {
            throw new IllegalArgumentException("Entity nu poate fi null");
        }
        if(entity.getId() == null) {
            throw new IllegalArgumentException("Id-ul entity-ului nu poate fi null");
        }
        val.validate(entity);
        String sql = "UPDATE friend_requests SET from_id = ?, to_id = ?, status = ?, date = ? WHERE id = ?";
        try{
            PreparedStatement statement = connection.prepareStatement(sql);
            statement.setLong(1, entity.getFrom());
            statement.setLong(2, entity.getTo());
            statement.setString(3, entity.getStatus().toString());
            statement.setTimestamp(4, Timestamp.valueOf(entity.getDate()));
            statement.setLong(5, entity.getId());

            return statement.executeUpdate() == 0 ? Optional.of(entity) : Optional.empty();
        } catch (SQLException e) {
            throw new RepoException("Eroare la update cerere" + e.getCause());
        }
    }

    public List<CererePrietenie> findPendingFor(Long userId) {
        String sql = "SELECT id, from_id, to_id, status, date " +
                "FROM friend_requests " +
                "WHERE to_id = ? AND status = 'PENDING' " +
                "ORDER BY date";
        try {
            PreparedStatement statement = connection.prepareStatement(sql);
            statement.setLong(1, userId);
            try(ResultSet resSet = statement.executeQuery()) {
                List<CererePrietenie> requests = new ArrayList<>();
                while(resSet.next()){
                    requests.add(fromRow(resSet));
                }
                return requests;
            }
        } catch (SQLException e) {
            throw new RepoException("Eroare la citirea cererilor primite" + e);
        }
    }
}

package social_network.repo;

import social_network.domain.CererePrietenie;
import social_network.domain.User;
import social_network.domain.validators.Validator;
import social_network.exceptions.ApplicationFailureException;
import social_network.exceptions.RepoException;

import java.sql.*;
import java.util.Optional;
import java.util.Properties;

public class CererePrietenieDbRepository implements Repository<Long, CererePrietenie>{
    private Validator<CererePrietenie> val;
    private Connection connection;
    private Properties props;

    public CererePrietenieDbRepository(Validator<CererePrietenie> val, Connection connection, Properties props) {
        this.val = val;
        this.props = props;
        try {
            connection = DriverManager.getConnection(
//                    "jdbc:postgresql://localhost:5432/socialnetwork",
                    props.getProperty("db.url"),
                    props.getProperty("db.user"),
                    props.getProperty("db.password")
//                    "postgres",
//                    "postgres"
            );
        } catch (SQLException e) {
            //e.printStackTrace();
            throw new ApplicationFailureException("Unable to connect to database", e);
        }
    }

    public CererePrietenie fromRow(ResultSet row) throws SQLException {
        CererePrietenie cp = new CererePrietenie(row.getLong("from"), row.getLong("to"), row.getString("status"), row.getDate("date"));
        cp.setId(row.getLong("id"));
        return cp;
    }

    @Override
    public Optional<CererePrietenie> findOne(Long id) {
        if(id == null) {
            throw new IllegalArgumentException("Id nu poate fi null");
        }
        String sql = "SELECT id, from, to, status, date FROM friend_requests WHERE id = ?";
        try{
            PreparedStatement statement = connection.prepareStatement(sql){
                statement.setLong(1, id);
                ResultSet resSet = statement.executeQuery();
                resSet.next() ? Optional.of(fromRow(resSet)) : Optional.empty();
            }
        } catch (SQLException e){
            throw new RepoException("Eroare la cautarea cererii" + e.getCause());
        }
    }

    @Override
    public Iterable<CererePrietenie> findAll() {
        return null;
    }

    @Override
    public Optional<CererePrietenie> save(CererePrietenie entity) {
        return Optional.empty();
    }

    @Override
    public Optional<CererePrietenie> delete(Long aLong) {
        return Optional.empty();
    }

    @Override
    public Optional<CererePrietenie> update(CererePrietenie entity) {
        return Optional.empty();
    }
}

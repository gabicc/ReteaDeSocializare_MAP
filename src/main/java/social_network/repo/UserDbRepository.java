package social_network.repo;

import social_network.domain.User;
import social_network.domain.validators.Validator;
import social_network.exceptions.ApplicationFailureException;
import social_network.exceptions.RepoException;
import social_network.repo.util.Page;
import social_network.repo.util.Pageable;
import social_network.repo.util.Sort;

import java.sql.*;
import java.util.*;

public class UserDbRepository implements PagingRepository<Long, User> {
    private Validator<User> validator;
    private final Connection connection;
    private Properties props;
//    private final String username;
//    private final String password;


    public UserDbRepository(Validator<User> validator, Properties props) {
        this.validator = validator;
        this.props = props;
//        this.username = username;
//        this.password = password;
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

    public User fromRow(ResultSet row) throws SQLException {
        User user = new User(row.getString("first_name"), row.getString("last_name"));
        user.setId(row.getLong("id"));
        return user;
    }

    @Override
    public Optional<User> findOne(Long id) {
//        return null;
        if(id == null) {
            throw new IllegalArgumentException("Id nu poate fi null");
        }
        String sql = "SELECT id, first_name, last_name FROM users WHERE id = ?";
        try {
            PreparedStatement statement = connection.prepareStatement(sql); {
                statement.setLong(1, id);
                ResultSet resSet = statement.executeQuery();
                return resSet.next() ? Optional.of(fromRow(resSet)) : Optional.empty();
            }
        } catch(SQLException e) {
            throw new RepoException("Eroare la cautarea userului", e.getCause());
        }
    }



    @Override
    public Iterable<User> findAll() {
        List<User> users =new ArrayList<>();
        String sql = "SELECT id, first_name, last_name FROM users ORDER BY id";
        try{
            PreparedStatement statement = connection.prepareStatement(sql); {
                ResultSet resSet =statement.executeQuery();
                while(resSet.next()) {
                    users.add(fromRow(resSet));
                }
                return users;
            }
        } catch (SQLException e) {
            throw new RepoException("Eroare la citirea userilor (findAll)", e.getCause());
        }
    }

    @Override
    public Optional<User> save(User entity) {
        if(entity == null) {
            throw new IllegalArgumentException("Entity nu poate fi null");
        }
        validator.validate(entity);
//        if(entity.getId() == null) {
//            throw new IllegalArgumentException("Id nu poate fi null");
//        }
        String sql = "INSERT INTO users(first_name, last_name) VALUES (?, ?)";
        try{
            PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            statement.setString(1, entity.getFirstName());
            statement.setString(2, entity.getLastName());

            statement.executeUpdate();

            ResultSet resSet = statement.getGeneratedKeys();
            if(!resSet.next()) {
                throw new IllegalArgumentException("Nu s-a generat id");
            }
            else{
                entity.setId(resSet.getLong(1));
            }
            return Optional.empty();

        } catch (SQLException e) {
            throw new RepoException("Eroare la save user", e.getCause());
        }
    }

    @Override
    public Optional<User> delete(Long id) {
        if(id == null){
            throw new IllegalArgumentException("Id nu poate fi null");
        }
        String sql = "DELETE FROM users WHERE id = ? RETURNING id, first_name, last_name";
        try{
            PreparedStatement statement = connection.prepareStatement(sql);
            statement.setLong(1, id);
            ResultSet resSet = statement.executeQuery();
            return resSet.next() ? Optional.of(fromRow(resSet)) : Optional.empty();
        } catch (SQLException e) {
            throw new RepoException("Eroare la delete user", e.getCause());
        }
    }


    /**
     *
     * @param entity entity must not be null
     * @return optional of the user
     */
    @Override
    public Optional<User> update(User entity) {
        if(entity == null) {
            throw new IllegalArgumentException("Entity nu poate fi null");
        }
        validator.validate(entity);
        if(entity.getId() == null) {
            throw new IllegalArgumentException("Id nu poate fi null");
        }
        String sql = "UPDATE users SET first_name = ?, last_name = ? WHERE id = ?";
        try{
            PreparedStatement statement = connection.prepareStatement(sql);
            statement.setString(1, entity.getFirstName());
            statement.setString(2, entity.getLastName());
            statement.setLong(3, entity.getId());
            return statement.executeUpdate() == 0 ? Optional.of(entity) : Optional.empty();
        } catch (SQLException e) {
            throw new RepoException("Eroare la update user", e.getCause());
        }
    }

    private int count(Connection connection) throws SQLException {
        String sql = "SELECT COUNT(*) AS count FROM users";
        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            int totalNumberOfUsers = 0;
            if (result.next()) {
                totalNumberOfUsers = result.getInt("count");
            }
            return totalNumberOfUsers;
        }
    }

    public List<User> findAllOnPage(Connection connection, Pageable pageable) throws SQLException {
        List<User> usersOnPage = new ArrayList<>();
        String sql = "SELECT id, first_name, last_name FROM users ORDER BY id LIMIT ? OFFSET ?";
        PreparedStatement statement = connection.prepareStatement(sql);
        statement.setInt(1, pageable.getPageSize());
        statement.setInt(2, pageable.getPageNumber() * pageable.getPageSize());
        ResultSet resSet = statement.executeQuery();

        while (resSet.next()) {
            usersOnPage.add(fromRow(resSet));
        }

        return usersOnPage;
    }

    @Override
    public Page<User> findAllOnPage(Pageable pageable) {
        try  {//(connection) {
            int totalNumberOfUsers = count(connection);
            List<User> usersOnPage;
            if(totalNumberOfUsers > 0) {
                usersOnPage =findAllOnPage(connection, (Pageable) pageable);
            }
            else{
                usersOnPage = new ArrayList<>();
            }
            return new Page<>(usersOnPage, totalNumberOfUsers);
        } catch (SQLException e) {
            throw new RepoException("Eroare la încărcarea userilor", e);
        }
    }

    // ORDER BY cannot use "?" parameters, so the column name is taken only from this whitelist
    // (never concatenate user input directly into SQL -> SQL injection).
    private static final Map<String, String> SORT_COLUMNS = Map.of(
            "first_name", "first_name",
            "last_name", "last_name"
    );

    @Override
    public Page<User> findAllOnPage(Pageable pageable, Sort sort) {
        String field = sort.field() == null ? "" : sort.field().trim().toLowerCase();
        String column =SORT_COLUMNS.get(field);
        if(column == null) {
            throw new IllegalArgumentException("Cannot sort by: " + sort.field() + ". Allowed: " + SORT_COLUMNS.keySet());
        }

        String sql = "SELECT id, first_name, last_name FROM users ORDER BY " +
                column + (sort.ascending() ? " ASC " : " DESC ") + "LIMIT ? OFFSET ?";
        try{//(connection) {
            int totalNumberOfUsers = count(connection);
            List<User> usersOnPage = new ArrayList<>();
            try(PreparedStatement statement = connection.prepareStatement(sql)){
                statement.setInt(1, pageable.getPageSize());
                statement.setInt(2, pageable.getPageNumber() * pageable.getPageSize());
                try(ResultSet resSet = statement.executeQuery()) {
                    while (resSet.next()) {
                        User u = new User(resSet.getString("first_name"),
                                resSet.getString("last_name"));
                        u.setId(resSet.getLong("id"));
                        usersOnPage.add(u);
                    }
                }
            }
            return new Page<>(usersOnPage, totalNumberOfUsers);
        } catch (SQLException e) {
            throw new RepoException("Sorted pagination failed", e);
        }
    }
}

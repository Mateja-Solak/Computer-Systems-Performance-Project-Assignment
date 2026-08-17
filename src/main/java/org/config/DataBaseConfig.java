package org.config;
import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
public class DataBaseConfig {
    public String host;
    public String port;
    public String dbName;
    private String username;
    private String password;
    private String dbType; //posto imamo i mysql i postgresql

    public DataBaseConfig(String host, String port, String dbName,
                          String username, String password, String dbType) {
        this.host = host;
        this.port = port;
        this.dbName = dbName;
        this.username = username;
        this.password = password;
        this.dbType = dbType;
    }
    private String buildUrl() {
        if (dbType.equals("mysql")) {
            return "jdbc:mysql://" + host + ":" + port + "/" + dbName
                    + "?useSSL=false&allowPublicKeyRetrieval=true";
        } else {
            return "jdbc:postgresql://" + host + ":" + port + "/" + dbName;
        }
    }

    public Connection buildConnection() throws SQLException {
        String url = buildUrl();
        Connection conn = DriverManager.getConnection(url, username, password);

        if (dbType.equals("postgresql")) {
            conn.createStatement().execute("SET search_path TO public");
        }

        return conn;
    }

    // Dodaj getter za dbName
    public String getDbName() {
        return dbName;
    }
    public SessionFactory  buildSessionFactory()
    {
       Configuration config=new Configuration();
       //postavljanje url na osnovu tipa baze
        String url = buildUrl();
        config.setProperty("hibernate.connection.url", url);
        config.setProperty("hibernate.connection.username", username);
        config.setProperty("hibernate.connection.password", password);
        // Dialect - Hibernate mora znati s kojom bazom prica
        if (dbType.equals("mysql")) {
            config.setProperty("hibernate.connection.driver_class",
                    "com.mysql.cj.jdbc.Driver");
        } else if (dbType.equals("postgresql")) {
            config.setProperty("hibernate.dialect",
                    "org.hibernate.dialect.PostgreSQLDialect");
            config.setProperty("hibernate.connection.driver_class",
                    "org.postgresql.Driver");
        }
        // Batch size - vazno za performanse!
        config.setProperty("hibernate.jdbc.batch_size", "100");

        return config.buildSessionFactory();
    }


}

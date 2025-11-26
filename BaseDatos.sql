CREATE DATABASE Test;

USE Test;

CREATE TABLE usuarios (
    id INT NOT NULL AUTO_INCREMENT,
    user VARCHAR(50) NOT NULL,
    password VARCHAR(100) NOT NULL,
    PRIMARY KEY (id)
);
CREATE TABLE session (
    sessionid VARCHAR(50) NOT NULL,
    user VARCHAR(50) NOT NULL,
    PRIMARY KEY (sessionid)
);
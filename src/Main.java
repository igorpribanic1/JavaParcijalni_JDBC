import util.DataSourceUtil;

import javax.sql.DataSource;
import java.sql.*;
import java.util.Scanner;


public class Main {
    public static DataSource dataSource = DataSourceUtil.createDataSource();

    public static void main(String[] args) {

        try (Connection connection = dataSource.getConnection()) {
            System.out.println("Uspješno ste spojeni na bazu!");

            upisiPolaznika("Pero", "Perić");
            upisiPolaznika("Ivan", "Horvat");

            upisiProgramObrazovanja("Prvi program obrazovanja", 10);
            upisiProgramObrazovanja("Drugi program obrazovanja", 8);

            upisiPolaznikaUProgramObrazovanja(1, 1);
            upisiPolaznikaUProgramObrazovanja(2, 2);

            prebaciPolaznikaUProgramObrazovanja(1,1,2);

            ispisiPodatkePrograma();

        } catch (SQLException e) {
            System.err.println("Greška pri spajanju na bazu!");
            e.printStackTrace();
        }




    }


    /*
    CREATE PROCEDURE [dbo].[UpisiPolaznika]
        @Ime nvarchar(100), @Prezime nvarchar(100)
    AS
    BEGIN
        INSERT INTO Polaznik (Ime, Prezime) VALUES (@Ime, @Prezime)
    END
    */

    public static void upisiPolaznika(String ime, String prezime){

        try (Connection connection = dataSource.getConnection()) {
            CallableStatement cs = connection.prepareCall("{call UpisiPolaznika(?, ?)}");
            cs.setString(1, ime);
            cs.setString(2, prezime);
            cs.executeUpdate();

            System.out.println("Polaznik " + ime + " " + prezime + " uspješno je upisan u bazu!");

        } catch (SQLException e) {
            System.err.println("Greška pri spajanju na bazu!");
            e.printStackTrace();
        }
    }


    /*
    CREATE PROCEDURE UpisiProgramObrazovanja
        @Naziv nvarchar(100), @CSVET int
    AS
    BEGIN
        INSERT INTO ProgramObrazovanja (Naziv, CSVET) VALUES (@Naziv, @CSVET)
    END
    */

    public static void upisiProgramObrazovanja(String naziv, int CSVET){

        try (Connection connection = dataSource.getConnection()) {
            CallableStatement cs = connection.prepareCall("{call UpisiProgramObrazovanja(?, ?)}");
            cs.setString(1, naziv);
            cs.setInt(2, CSVET);
            cs.executeUpdate();

            System.out.println("Program obrazovanja " + naziv + " CSVET = " + CSVET + " uspješno je upisan u bazu!");

        } catch (SQLException e) {
            System.err.println("Greška pri spajanju na bazu!");
            e.printStackTrace();
        }
    }



    /*
    CREATE PROCEDURE UpisiPolaznikaUProgramObrazovanja
        @ProgramObrazovanjaID int, @PolaznikID int
    AS
    BEGIN
        INSERT INTO Upis (IDProgramObrazovanja, IDPolaznik) VALUES (@ProgramObrazovanjaID, @PolaznikID)
    END
    */

    public static void upisiPolaznikaUProgramObrazovanja(int programID, int polaznikID){

        try (Connection connection = dataSource.getConnection()) {
            CallableStatement cs = connection.prepareCall("{call UpisiPolaznikaUProgramObrazovanja(?, ?)}");
            cs.setInt(1, programID);
            cs.setInt(2, polaznikID);
            cs.executeUpdate();

            System.out.println("Polaznik ID = " + polaznikID + " je uspješno upisan u program obrazovanja ID = " + programID + "!");

        } catch (SQLException e) {
            System.err.println("Greška pri spajanju na bazu!");
            e.printStackTrace();
        }
    }



    // Nisam siguran zašto smo ovdje trebali koristiti transakciju.
    // Možda radi vježbe?
    // Zar to ne bi bilo jednostavnije s klasičnim updateom i da se samo promijeni IDProgramaObrazovanja
    public static void prebaciPolaznikaUProgramObrazovanja(int polaznikID, int stariProgramID, int noviProgramID){
        try (Connection connection = dataSource.getConnection()) {
            try (PreparedStatement pstmt1 = connection.prepareStatement("DELETE FROM Upis WHERE IDProgramObrazovanja = ? AND IDPolaznik = ?");
                 PreparedStatement pstmt2 = connection.prepareStatement("INSERT INTO Upis (IDProgramObrazovanja, IDPolaznik) VALUES (?, ?)")) {

                connection.setAutoCommit(false);

                pstmt1.setInt(1, stariProgramID);
                pstmt1.setInt(2, polaznikID);
                pstmt1.executeUpdate();

                pstmt2.setInt(1, noviProgramID);
                pstmt2.setInt(2, polaznikID);
                pstmt2.execute();

                connection.commit();
                System.out.println("Prebacivanje Polaznika ID = " + polaznikID + " s Programa ID = " + stariProgramID + " na Program ID = " + noviProgramID + " je uspješno provedeno!");
            } catch (SQLException e) {
                connection.rollback();
                System.err.println("Prebacivanje Polaznika nije bilo uspješno!");
            }
        } catch (SQLException e) {
            System.err.println("Greška pri spajanju na bazu!");
            e.printStackTrace();
        }
    }


    public static void ispisiPodatkePrograma(){
        try{
            String programID;
            String sql;
            Scanner sc = new Scanner(System.in);
            System.out.println("Upišite ID Programa obrazovanja za koji želite ispisati sve podatke: ");
            programID = sc.nextLine();

            sql = "SELECT pl.Ime AS Ime, pl.Prezime AS Prezime, prg.Naziv AS Program, prg.CSVET AS CSVET " +
                    "FROM Polaznik AS pl " +
                    "INNER JOIN Upis AS u " +
                    "ON u.IDPolaznik = pl.PolaznikID " +
                    "INNER JOIN ProgramObrazovanja AS prg " +
                    "ON prg.ProgramObrazovanjaID = u.IDProgramObrazovanja " +
                    "WHERE prg.ProgramObrazovanjaID = ? " +
                    "ORDER BY pl.Prezime, pl.Ime";

            try (Connection connection = dataSource.getConnection();
                 PreparedStatement pstmt = connection.prepareStatement(sql)) {

                ResultSet rs;
                pstmt.setInt(1, Integer.valueOf(programID));
                rs = pstmt.executeQuery();

                if (!rs.next()) {
                    System.out.println("Za upisani ID Programa nema upisanih podataka!");
                } else {
                    do {
                        System.out.println("Polaznik " +
                                rs.getString("Ime") + " " +
                                rs.getString("Prezime") + " upisao je program " +
                                rs.getString("Program") + " s CSVET = " +
                                rs.getInt("CSVET"));
                    } while (rs.next());
                }

                rs.close();

            } catch (SQLException e) {
                System.err.println("Greška pri spajanju na bazu!");
                e.printStackTrace();
            }

        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

}
package common;

import java.rmi.Remote;
import java.rmi.RemoteException;

public interface ScoreInterface extends Remote {
    AnswerResult gradeAnswer(String gameId, String playerName, AnswerSubmission answer) throws RemoteException;

    int finishAttempt(String gameId, String playerName, AnswerSubmission[] answers) throws RemoteException;

    void saveScore(String gameId, String playerName, int points) throws RemoteException;

    String getLeaderboard(String gameId) throws RemoteException;
}

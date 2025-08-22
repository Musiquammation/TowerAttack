package towers.net;

import java.io.IOException;
import java.net.Socket;

import gameengine.data.net.ClientConnection;
import gameengine.data.net.Server;
import towers.PlayerTeam;

public class GameConnection extends ClientConnection<GameConnection> {
	public PlayerTeam player;
	
	public GameConnection(Server<GameConnection> server, Socket socket, byte id) throws IOException {
		super(server, socket, id);
	}

}

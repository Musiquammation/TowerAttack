package towers.net;

import java.io.IOException;
import java.net.Socket;
import java.util.ArrayList;

import gameengine.GameEngine;
import gameengine.GameEngine.Format;
import gameengine.data.net.Server;
import gameengine.geometry.pos.Position;
import towers.ClientGame;
import towers.Fighter;
import towers.Munition;
import towers.PlayerTeam;
import towers.ServerGame;
import towers.net.elements.ServTower;
import towers.net.elements.ServTower.SpawnControl;

public class GameServer extends Server<GameConnection> {
	public static void main(String[] args) {
		new Thread(new GameServer()).start();
	}
	

	public int fighterID = 0;
	public final GameEngine<ServerGame> engine;
	public GameConnection northClient, southClient;
	private boolean northAllowed = false;
	
	public GameServer() {
		this.engine = new GameEngine<>(
			null,
			new ServerGame(this),
			Format.CLASSIC,
			
			ServTower.class,
			Fighter.class,
			Munition.class
		);
		new Thread(this.engine::start, "Game").start();
	}
	
	
	
	
	private Communication<GameConnection> firstConnectionData(String name) {
		return c -> {
			c.output.write(0);
			Server.writeString(c.output, name);
			Server.writeObject(c.output, this.engine.getElements(ServTower.class));
			c.addRun(cc -> {
				cc.output.write(1);
				cc.output.write(this.northAllowed  ? 0 : 1);
				this.northAllowed = true;
			});
		};
	}
	
	@SuppressWarnings("unchecked")
	@Override
	public Communication<GameConnection>[] userInstructions() {
		return (Communication<GameConnection>[])new Communication[] {
			// 0: accept a new connection
			// reads the name
			// sends the map
			(Communication<GameConnection>) client -> {
				client.player = new PlayerTeam(Server.readString(client.input), this.northClient == null);
				
				if (this.northClient == null) {
					this.northClient = client;
					
				} else {
					this.southClient = client;
					
					this.northClient.addRun(firstConnectionData(this.southClient.player.name));
					this.southClient.addRun(firstConnectionData(this.northClient.player.name));
					
					synchronized (this.engine.game) {
						this.engine.game.notify();
					}
				}
			},
			
			// 1: player target on a point
			// reads {float x, float y, float radius}
			(Communication<GameConnection>) client -> {
				Position center = new Position(
					Server.readFloat(client.input),
					Server.readFloat(client.input)
				);
				float squaredRadius = Server.readFloat(client.input);
				
				boolean side = squaredRadius > 0;
				squaredRadius *= squaredRadius;
				
				
				for (var j : this.engine.getElements(Fighter.class)) {
					var i = (Fighter<?>)j;
					var d = Math.abs(center.distance(i.pos));
					if (i.player == side && d < squaredRadius) {
						i.towerTarget = null;
						i.target = null;
						i.positionTarget = center;
					}
				}
			},
			
			// 2: tower mana modification
			// reads {short towerIndex, float manaAllowed}
			(Communication<GameConnection>) client -> {
				ServTower t = (ServTower) this.engine.getElements(ServTower.class).get(Server.readShort(client.input));
				t.allowedMana = Server.readFloat(client.input);
			},
			
			// 3: tower generation modification
			// reads {short towerIndex, byte... qttList}
			(Communication<GameConnection>) client -> {
				for (SpawnControl i : ((ServTower) this.engine.getElements(ServTower.class).get(Server.readShort(client.input))).spawnControls)
					i.quantity = (byte) client.input.read();
			} 

		};
	} 
	
	
	

	@Override
	public int port() {
		return 5000;
	}
	
	@Override
	public void onNewConnection(GameConnection created, GameConnection client) throws IOException {
		// Server.writeString(client.output, created.playerName);
	}

	@Override
	public void firstDiscussion(GameConnection client) throws IOException {
		// client.output.write(this.redAllowed ? 1 : 0);
		// this.redAllowed = true;
		// client.playerName = Server.readString(client.input);
		
	}

	@Override
	public GameConnection newClientConnection(Socket s, byte id) throws IOException {
		return new GameConnection(this, s, id);
	}
	
	// tower generation
	// returns the y of the camera
	public static float generate(GameEngine<ServerGame> engine) throws Throwable {
		ArrayList<ServTower> towers = new ArrayList<>();
		
		float y = 0;
		{
			short n = engine.game.startTowerNumber;
			short iterations;
			
			
			do {
				{
					float r = (float) Math.random();
					if (r > .5f)
						iterations = n;
					else
						iterations = (short) (n * (r + .5f));

				}
				boolean[] generated = new boolean[n];
				float[] repartition = GameEngine.randomRepartition((short)generated.length);
				
				
				for (short i = 0; i < iterations; i++) {
					short best = -1;
					float bestValue = -1;
					for (short j = 0; j < repartition.length; j++) {
						if (repartition[j] > bestValue) {
							best = j;
							bestValue = repartition[j];
						}
					}
					
					repartition[best] = -1;
					generated[best] = true;
				}
				
				float lineWidth=0;
				for (short i = 0; i < repartition.length; i++) {
					float v = (float)Math.random() * ServTower.MAX_GENERATION_WIDTH_SPACE + ServTower.ADDED_GENERATION_WIDTH_SPACE;
					repartition[i] = v;
					lineWidth += v;
				}
				
				float x = -lineWidth / 2;
				
				for (short i = 0; i < iterations; i++) {
					towers.add(new ServTower(new Position(x, y), false));
					x += repartition[i];
				}
				
				y += ClientGame.TOWER_HEIGHT_SPACE;
				
				n = iterations;
			
			} while (iterations > 1);
		}
				
		// duplicate for the two sides
		final float height = y * 2;
		engine.game.height = height;
		
		for (var t : towers)
			engine.add(ServTower.class, t);
		
		engine.game.towerNumber =  (short) towers.size();
		engine.game.trueBaitSelect = engine.game.towerNumber;
		for (var t : towers)
			engine.add(ServTower.class, new ServTower(new Position(t.pos.x, height - t.pos.y), true));
		
		return y + ClientGame.TOWER_HEIGHT_SPACE / 2;
		
	}
}

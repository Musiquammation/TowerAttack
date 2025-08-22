package towers.net;

import java.awt.Color;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Scanner;

import gameengine.GameEngine;
import gameengine.GameEngine.Format;
import gameengine.data.input.prompt.InputWindow;
import gameengine.data.input.prompt.LineInput;
import gameengine.data.input.prompt.TextInput;
import gameengine.data.net.Client;
import gameengine.data.net.Server;
import towers.ClientGame;
import towers.Fighter;
import towers.Munition;
import towers.Tower;
import towers.Fighter.NewTargetAnim;
import towers.net.elements.ServTower;

public class GameClient extends Client {

	
	ClientGame game;

	
	public GameClient() throws IOException {
		this.game = new ClientGame(this);
		var lineInput = new LineInput(500, 300);
		var engine = new GameEngine<ClientGame>(
			lineInput,
			this.game,
			Format.CLASSIC,
			
			Munition.class,
			Fighter.class,
			Tower.class,
			NewTargetAnim.class,
			ClientGame.MOUSE_GROUP_MARK,
			ClientGame.BAR_SLOT,
			ClientGame.TIMER_SLOT,
			Tower.CONTAINER_SLOT
			
		);
		engine.makeDrawn("Tower attack", ClientGame.WINDOW_COLOR.awt());
		
		new Thread(() -> {
			try {
				engine.start();
			} catch (Throwable e) {
				e.printStackTrace();
			}
		}).start();
		

		String playerName = "anonymous" + (int)(Math.random() * 1_000_000_000);
		
		/*String playerName;
		try {
			playerName = lineInput.waitInput(engine);
			if (playerName == null)
				throw new Throwable();
			
		} catch (Throwable e1) {
			try {
				System.out.println("Name: ");
				Scanner sc = new Scanner(System.in)
				playerName = sc.next();
				sc.close();
			} catch (Throwable e2) {
				playerName = "anonymous" + (int)(Math.random() * 1_000_000_000);
			}
		}*/

		
		this.connect(5000);
		this.addRun(() -> {
			this.writer.write(0);
			Server.writeString(this.writer, playerName);
		});
	}
	
	@SuppressWarnings("unchecked")
	@Override
	public Run[] userInstructions() throws IOException {
		return new Run[] {
			// 0: reads the name of its opponent and the map
			() -> {
				String name = Server.readString(reader);
				System.out.println("You are against " + name);
				
				ArrayList<ServTower> readMap = null;
				try {
					readMap = (ArrayList<ServTower>) Server.readObject(reader);
				} catch (ClassNotFoundException e) {
					e.printStackTrace();
				};
				
				
				ArrayList<Tower> map = new ArrayList<>();
				
				for (var i : readMap)
					map.add(new Tower(i));
				
				
				try {
					this.game.engine.addAll(Tower.class, map);
				} catch (Throwable e) {
					e.printStackTrace();
				}
			},
			
			// 1: the game starts
			() -> {
				this.game.gamePlayer = this.reader.read() != 0;
				// System.out.println(this.game.gamePlayer ? "north" : "south");
			},
			
			// 2: frame info
			// {ArrayList<Fighter> fighters, ArrayList<Munition> munitions, int timeLeft, float lifeCoef, float mana}
			() -> {
				// fighters
				try {
					var list = (Object[])Server.readObject(this.reader);
					ArrayList<Fighter<?>> retList = new ArrayList<>(list.length);
					
					for (short i = 0; i < list.length; i++) {
						var j = (Fighter<?>)list[i];
						j.lifeBar = j.generateLifeBar();
						retList.add(j);
					}

					this.game.engine.setElements(Fighter.class, retList);
					
				} catch (ClassNotFoundException e) {
					e.printStackTrace();
				}
				
				// munitions
				try {
					var list = (Object[])Server.readObject(this.reader);
					ArrayList<Munition> retList = new ArrayList<>(list.length);
					for (short i = 0; i < list.length; i++)
						retList.add((Munition)list[i]);
					
					this.game.engine.setElements(Munition.class, retList);
					
				} catch (ClassNotFoundException e) {
					e.printStackTrace();
				}
				
				// stats
				this.game.globalGameTime = Server.readInt(reader);
				this.game.lifeCoef = Server.readFloat(reader);
				this.game.mana = Server.readFloat(reader);
				
			},
			
			
			// 3: mana production modification
			// {float value}
			() -> this.game.nextManaBoostWidthAim = Server.readFloat(reader),
			
			// 4: tower owner modification
			// {short towerIndex, boolean value}
			() -> ((Tower)this.game.engine.getElements(Tower.class).get(Server.readShort(this.reader))).player = this.reader.read() == 1,
			
			// 5: end
			// {boolean victorySide}
			() -> {
				boolean victorySide = this.reader.read() == 1;
				this.game.finish(victorySide == this.game.gamePlayer);	
			},
			
			// 6: default camera y
			// {float y}
			() -> {
				this.game.engine.camera.y = Server.readFloat(this.reader);
				this.game.engine.camera.z = .03f;
			}
		};
	}
	
	
	

	@Override
	protected void onNewConnection() throws IOException {
		
	}
	
	
	
	@Override
	protected void firstDiscussion() throws IOException {
			
	}
}
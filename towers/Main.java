package towers;

import java.awt.Color;

import gameengine.GameEngine;
import gameengine.GameEngine.Format;
import gameengine.elements.RectArea;
import gameengine.geometry.pos.Position;
import gameengine.use.Game;
import towers.fighters.Bait;
import towers.fighters.Coward;
import towers.fighters.Gunner;
import towers.fighters.HomingHead;
import towers.fighters.Parasite;
import towers.fighters.Tank;
import towers.net.GameClient;
import towers.net.GameServer;

public class Main {


	public static void main(String[] args) {
		
		if (args.length != 0 && args[0] == "-test") {
			System.out.println(GameEngine.getStackTrace()); 
			return;
		}
		
		/*var g = new GameEngine<Game>(null, new Game() {
			
			@Override
			public void start() throws Throwable {
				
				
			}
			
			@Override
			public void end() throws Throwable {
				// TODO Auto-generated method stub
				
			}
			
			@Override
			public void beforeRun() throws Throwable {
				// TODO Auto-generated method stub
				
			}
			
			@Override
			public void afterRun() throws Throwable {
				// TODO Auto-generated method stub	
			}
		}, Format.CLASSIC);
		
		g.makeDrawn("Skin test", Color.BLUE);
		
		try {
			g.add(new Object(), new RectArea(new Position(100, 100), new Position(600, 600), gameengine.drawing.Color.BLACK, false));
			g.add(new Object(), Gunner.DECLARATION.skin(new Position(100, 100), new Position(600, 600)));			
		} catch (Throwable e) {
			e.printStackTrace();
		}*/
		
		try {
			new GameClient();
		} catch (Throwable e) {
			e.printStackTrace();
		}
		
		// TowerGame.generate(new TowerGame(null, true));
	}

}

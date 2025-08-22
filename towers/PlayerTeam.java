package towers;

import java.io.Serializable;
import java.util.ArrayList;

import gameengine.drawing.Color;
import towers.net.elements.ServTower;

public class PlayerTeam implements Serializable {
	private static final long serialVersionUID = -2224519385712683295L;
	public static final Color NORTH = new Color(63, 0, 255);
	public static final Color SOUTH = new Color(255, 0, 63);
	
	public static final PlayerTeam
		DEFAULT_NORTH = new PlayerTeam("North player", true),
		DEFAULT_SOUTH = new PlayerTeam("South player", false);
	
	
	public final Color color;
	public final boolean northSide;
	public String name;
	
	public float allLife;
	
	public float mana;
	private boolean defeatAvalible = false;
	
	public PlayerTeam(String name, boolean northSide) {
		this.name = name;
		this.northSide = northSide;
		this.color = northSide ? Color.RED : Color.CYAN;
	}

	
	public void frame(ServerGame game) throws Throwable {
		// mana		
		@SuppressWarnings("unchecked")
		ArrayList<ServTower> list = (ArrayList<ServTower>)game.engine.getElements(ServTower.class);
		
		float generatedMana = ServerGame.GENERATED_MANA * game.manaBoost * game.speed;
		this.mana += generatedMana;
		
		if (this.mana > ServerGame.MANA_MAX)
			this.mana = ServerGame.MANA_MAX;
		
		short length = (short) list.size();
		for (short i = 0; i < length; i++) {
			if (this.mana <= 0)
				break;

			ServTower j = list.get(i);
			if (j.player != this.northSide)
				continue;
			
			float cost = j.allowedMana * generatedMana;
			j.takeMana(game, cost);
			this.mana -= cost;
		}

		
		float allLife = 0;
		@SuppressWarnings("unchecked")
		ArrayList<ServTower> l = game.engine.getElements(ServTower.class);
		for (ServTower i : l)
			if (i.player == this.northSide)
				allLife += i.life;
		
		if (this.allLife != 0)
			this.defeatAvalible = true;
		
		if (defeatAvalible  && this.allLife == 0) {
			game.server.northClient.addRun(c -> {
				c.output.write(5);
				c.output.write(this.northSide ? 0 : 1);
			});
			
			game.server.southClient.addRun(c -> {
				c.output.write(5);
				c.output.write(this.northSide ? 0 : 1);
			});
			
			game.engine.alive = false;
		}
		
		this.allLife = allLife;
	}
	
	

}

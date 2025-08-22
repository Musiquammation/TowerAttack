package towers.net.elements;

import java.io.Serializable;
import java.util.ArrayList;

import gameengine.GameEngine;
import gameengine.data.net.Server;
import gameengine.elements.Text;
import gameengine.elements.Element.Ingame;
import gameengine.geometry.pos.Position;
import gameengine.use.Game;
import gameengine.use.GameAction;
import towers.Fighter;
import towers.ServerGame;
import towers.Fighter.FighterDecl;
import towers.Tower.Line;
import towers.fighters.Bait;

public class ServTower extends Ingame implements GameAction<Game> {
	private static final long serialVersionUID = 836466077093088844L;

	public static final float TOWER_RADIUS = 400f;
	public static final float MAX_GENERATION_WIDTH_SPACE = 10 * TOWER_RADIUS;
	public static final float ADDED_GENERATION_WIDTH_SPACE = TOWER_RADIUS;
	public static final float LIFE = 7000;
	
	public transient float enemySum = 0;
	public transient boolean blockingElements = false;
	public float life = LIFE;
	public boolean player;
	public float allowedMana = 0;
	public float mana = 0f;
	public transient ArrayList<SpawnControl> spawnControls = new ArrayList<>();
	public short towerNumber;
	
	public ServTower(Position pos, boolean player) {
		super(pos);
		this.player = player;
	}
	
	
	public float lapCost() {
		float ret = 0;
		
		for (SpawnControl i : this.spawnControls)
			ret += i.declarator.manaPrice * i.quantity;
		
		return ret;
	}
	
	@Override
	public Position getCenter() {
		return new Position(this.pos);
	}
	
	public void takeMana(ServerGame game, float givenMana) throws CloneNotSupportedException, Throwable {
		this.mana += givenMana;
		
		float cost = this.lapCost();
		
		if (this.mana >= cost) {
			this.mana -= cost;
			
			/*for (var i : this.spawnControls)
				for (short j = 0; j < i.quantity; j++)
					game.engine.add(Fighter.class, i.declarator.generate(this, 0));*/
			
			for (var i : this.spawnControls) {
				for (short j = 0; j < i.quantity; j++) {
					var e = i.declarator.generate(this, 0);
					game.engine.add(Fighter.class, e);
				}
			}
		}
	}
	
	@Override
	public void onAdd(@SuppressWarnings("rawtypes") GameEngine e) throws Throwable {
		for (var i : ServerGame.FIGHTER_DECLARATIONS)
			this.spawnControls.add(new SpawnControl((byte) 0, i));
	}
	
	
	@SuppressWarnings("unchecked")
	@Override
	public boolean frame(Game game) throws Throwable {
		this.enemySum = 0;
		for (Fighter<?> i : (ArrayList<Fighter<?>>)game.engine.inRange(Fighter.class, getCenter(), TOWER_RADIUS))
			if (i.player != this.player)
				this.enemySum += i.declarator.manaPrice;
		
		return false;
	}

	@Override
	protected Position dim() {
		return new Position(TOWER_RADIUS, TOWER_RADIUS);
	}
	
	
	public static class SpawnControl implements Serializable {
		private static final long serialVersionUID = -8892037732941207312L;
		public byte quantity;
		public FighterDecl<?> declarator;
		public transient Line line;
		public transient Text qttText;
		
		public SpawnControl(byte quantity, FighterDecl<?> declarator) {
			this.quantity = quantity;
			this.declarator = declarator;
		}
		
		@Override
		public String toString() {
			return "x" + quantity + " of " + declarator;
		}
		
	}


	public void hitBy(float damages, ServerGame game) {
		this.life -= damages;
		
		if (this.life <= 0) {
			this.player = !this.player;
			this.life = LIFE;
			
			short index = (short) game.engine.getElements(ServTower.class).indexOf(this);
			
			game.server.northClient.addRun(c -> {
				c.output.write(4);
				Server.writeShort(c.output, index);
				c.output.write(this.player ? 1 : 0);
			});

			game.server.southClient.addRun(c -> {
				c.output.write(4);
				Server.writeShort(c.output, index);
				c.output.write(this.player ? 1 : 0);
			});
		}
		
		
		
		
	}
	

}

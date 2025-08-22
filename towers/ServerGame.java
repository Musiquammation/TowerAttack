package towers;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.ConcurrentModificationException;

import gameengine.GameEngine;
import gameengine.data.net.Server;
import gameengine.data.net.Server.Communication;
import gameengine.drawing.Color;
import gameengine.use.Game;
import towers.Fighter.FighterDecl;
import towers.fighters.Bait;
import towers.fighters.Coward;
import towers.fighters.Gunner;
import towers.fighters.HomingHead;
import towers.fighters.Parasite;
import towers.fighters.Tank;
import towers.net.GameServer;

@SuppressWarnings("unchecked")
public class ServerGame extends Game {
	private static final long serialVersionUID = 8361412803329862916L;
	public static final float GENERATED_MANA = 50, MANA_MAX = GENERATED_MANA * 200;
	public static final ArrayList<FighterDecl<?>> FIGHTER_DECLARATIONS = new ArrayList<>();
	
	public static final float GAME_DURATION = 300, PREPARATION_DURATION = 30, NEXT_MANA_BOOST_DELAY = 15; // in seconds
	
	
	
	
	static {
		FIGHTER_DECLARATIONS.addAll((Collection<? extends FighterDecl<?>>) Arrays.asList(new FighterDecl[] {
			Bait.DECLARATION,
			Parasite.DECLARATION,
			Coward.DECLARATION,
			HomingHead.DECLARATION,
			Gunner.DECLARATION,
			Tank.DECLARATION
		}));
	}
	
	private short manaBoostIteration = 0;
	public final float[] manaBoostRepartition;
	public float width, height;
	public final short startTowerNumber = 8;
	public float manaBoost = 0;
	 
	// all in seconds
	public float globalGameTime = GAME_DURATION;
	public boolean preparationTime = true;
	public float nextManaBoostTime = NEXT_MANA_BOOST_DELAY;

	public final GameServer server;
	
	public short falseBaitSelect, trueBaitSelect;
	public short towerNumber;
	
	
	
	public ServerGame(GameServer server) {
		this.manaBoostRepartition = GameEngine.randomRepartition((short) (GAME_DURATION / NEXT_MANA_BOOST_DELAY));
		this.server = server;
	}
	
	
	
	
	@Override
	public void start() throws Throwable {
		final float yCam = GameServer.generate(engine);
		
		synchronized (this) {
			this.wait();
		}

		{
			final Communication<?> com = c -> {
				c.output.write(6);
				Server.writeFloat(c.output, yCam);
			};
			
			this.server.northClient.addRun(com);
			this.server.southClient.addRun(com);			
		}
		 
		this.server.northClient.addRunForever(c -> {
			c.output.write(2);
			
			try {
				Server.writeObject(c.output, this.engine.getElements(Fighter.class).toArray());				
			} catch (ConcurrentModificationException e) {
				e.printStackTrace();
			}
			
			try {
				Server.writeObject(c.output, this.engine.getElements(Munition.class).toArray());				
			} catch (ConcurrentModificationException e) {
				e.printStackTrace();
			}
			
			Server.writeInt(c.output, (int)this.globalGameTime);
			Server.writeFloat(c.output, this.server.northClient.player.allLife / (this.server.northClient.player.allLife + this.server.southClient.player.allLife));
			Server.writeFloat(c.output, this.server.southClient.player.mana);
		});
		
		this.server.southClient.addRunForever(c -> {
			c.output.write(2);
			
			try {
				Server.writeObject(c.output, this.engine.getElements(Fighter.class).toArray());				
			} catch (ConcurrentModificationException e) {
				e.printStackTrace();
			}
			
			try {
				Server.writeObject(c.output, this.engine.getElements(Munition.class).toArray());				
			} catch (ConcurrentModificationException e) {
				e.printStackTrace();
			}
			
			Server.writeInt(c.output, (int)this.globalGameTime);
			Server.writeFloat(c.output, this.server.southClient.player.allLife / (this.server.northClient.player.allLife + this.server.southClient.player.allLife));
			Server.writeFloat(c.output, this.server.northClient.player.mana);
		});
		
		this.globalGameTime += PREPARATION_DURATION;
		
	}

	@Override
	public void beforeRun() throws Throwable {
	}

	@Override
	public void afterRun() throws Throwable {
		this.server.northClient.player.frame(this);
		this.server.southClient.player.frame(this);
		
		
		
		// Time
		this.globalGameTime -= speed / 60f;
		
		if (this.globalGameTime < 0) {
			boolean winner = this.server.northClient.player.allLife > this.server.southClient.player.allLife
			               ? this.server.northClient.player.northSide
			               : this.server.southClient.player.northSide;
			
			this.server.northClient.addRun(c -> {
				c.output.write(5);
				c.output.write(winner ? 1 : 0);
			});
			
			this.server.southClient.addRun(c -> {
				c.output.write(5);
				c.output.write(winner ? 1 : 0);
			});
			
			this.engine.alive = false;
		}
		
		
		
		if (this.preparationTime) {
			if (this.globalGameTime <= GAME_DURATION) {
				this.preparationTime = false;
				this.manaBoost += 1;
			}
			
		} else {
			this.nextManaBoostTime -= speed / 60f;			
			if (this.nextManaBoostTime < 0) {
				this.nextManaBoostTime += NEXT_MANA_BOOST_DELAY;
				this.manaBoost += this.manaBoostRepartition[this.manaBoostIteration];
				
				this.server.northClient.addRun(c -> {
					c.output.write(3);
					Server.writeFloat(c.output, this.manaBoost - 1);
				});
				
				this.server.southClient.addRun(c -> {
					c.output.write(3);
					Server.writeFloat(c.output, this.manaBoost - 1);
				});
				
				
				this.manaBoostIteration++;
			}
		}
		
		
	}
	

	@Override
	public void end() throws Throwable {
		
	}

}

package towers;

import gameengine.GameEngine;
import gameengine.GameEngine.Format;
import gameengine.data.net.Server;
import gameengine.data.tree.TreeBuilder;
import gameengine.drawing.Color;
import gameengine.elements.Bar;
import gameengine.elements.BorderRect;
import gameengine.elements.Container;
import gameengine.elements.Radius;
import gameengine.elements.RectArea;
import gameengine.elements.Text;
import gameengine.event.window.Keydown.Letter;
import gameengine.event.window.Mouse.Button;
import gameengine.geometry.placement.Relative;
import gameengine.geometry.placement.TextAlign;
import gameengine.geometry.pos.Position;
import gameengine.use.Game;
import towers.Fighter.NewTargetAnim;
import towers.net.GameClient;

public class ClientGame extends Game {
	private static final long serialVersionUID = -8471044335419963752L;
	
	public static final Object
		MOUSE_GROUP_MARK = new Object(),
		BAR_SLOT = new Object(),
		TIMER_SLOT = new Object();

	
	public static final Color
		WINDOW_COLOR = new Color(249, 234, 225),
		TOWER_MENU_COLOR = new Color(204, 139, 134),
		FIGHTER_COLOR = new Color(125, 79, 80),
		MANA_COLOR = new Color(255, 175, 204);
	
	
	public boolean gamePlayer;
	public float lifeCoef = .5f;
	
	public static final float TOWER_HEIGHT_SPACE = Tower.TOWER_RADIUS * 6;
	
	private Radius mouseGroupMark;
	
	public int globalGameTime = Integer.MAX_VALUE;
	private Container timerElement;
	private Text timerTimeElement;
	private Relative nextManaBoostElement;
	public float nextManaBoostWidthAim = 0;
	
	
	public Bar manaBar, lifeBar;
	
	public float mana, manaMax=1;
	public final GameClient client;
	
	public ClientGame(GameClient client) {
		this.client = client;
	}
	
	
	@Override
	public void start() throws Throwable {
		
		// this.width = GameEngine.WIDTH() * 10;
		
		{
			Position dim = new Position(300, 50);
			
			this.timerTimeElement = new Text("WAITING", Color.WHITE, 1, null, null, null);
			this.timerTimeElement.alignX = TextAlign.CENTER;
			
			this.nextManaBoostElement = new Relative(0, 0, 0, 1, new RectArea(MANA_COLOR));
			
			this.timerElement = new Container(false, new TreeBuilder<Relative>(
				new Relative(0, 0, 1, 1, new BorderRect(new Position((GameEngine.WIDTH() - dim.x) / 2, 12.5f), dim, MANA_COLOR, false)),
				
				new TreeBuilder<Relative>(
					this.nextManaBoostElement
				),
				
				new TreeBuilder<Relative>(
					new Relative(0, 0, 1, .7f, this.timerTimeElement)
				)
			).cast());
			engine.add(TIMER_SLOT, this.timerElement);
		}
		
		
		this.manaBar = new Bar(
			new Position(100, 125),
			new Position(GameEngine.WIDTH() - 200, 30),
			() -> ServerGame.MANA_MAX - this.mana,
			() -> ServerGame.MANA_MAX,
			() -> MANA_COLOR,
			() -> new Color(MANA_COLOR, 100),
			false
		);
		engine.add(BAR_SLOT, manaBar);
		
		
		this.lifeBar = new Bar(
			new Position(100, 75),
			new Position(GameEngine.WIDTH() - 200, 30),
			() -> this.lifeCoef,
			() -> 1f,
			() -> this.gamePlayer ? PlayerTeam.NORTH : PlayerTeam.SOUTH,
			() -> this.gamePlayer ? PlayerTeam.SOUTH : PlayerTeam.NORTH,
			false
		);
		engine.add(BAR_SLOT, lifeBar);
		
		
	}

	@Override
	public void beforeRun() throws Throwable {
		
	}

	@Override
	public void afterRun() throws Throwable {
		// Mouse moves
		if (engine.mouse.clicking && engine.mouse.button == Button.LEFT)
			engine.camera.add(engine.mouse.move, engine.game.speed / engine.camera.z);
		
		if (engine.mouse.clicking && engine.mouse.button == Button.RIGHT) {
			if (this.mouseGroupMark == null) {
				this.mouseGroupMark = new Radius(new Position(engine.mouse.gamePos), 0, new Color(Color.WHITE, 100));
				engine.add(MOUSE_GROUP_MARK, mouseGroupMark);
			}
			this.mouseGroupMark.setRadius((float)Math.sqrt(engine.mouse.gamePos.distance(this.mouseGroupMark.pos)));
			
			if (engine.key.use(Letter.ESCAPE)) {
				engine.remove(MOUSE_GROUP_MARK, mouseGroupMark);
				this.mouseGroupMark = null;
			}
			
		} else if (this.mouseGroupMark != null) {
			final Position center = this.mouseGroupMark.pos;
			final float radius = this.mouseGroupMark.getRadius();
			
			this.client.addRun(() -> {
				var w = this.client.writer;
				w.write(1);
				Server.writeFloat(w, center.x);
				Server.writeFloat(w, center.y);
				Server.writeFloat(w, this.gamePlayer ? radius : -radius);
			});
			
			engine.remove(MOUSE_GROUP_MARK, mouseGroupMark);
			this.mouseGroupMark = null;
		}
		
		if (engine.mouse.isScrolling) {
			if (engine.mouse.scrollUp)
				engine.camera.z += engine.camera.z * speed / 5;
			else
				engine.camera.z -= engine.camera.z * speed / 5;
		}
		
		
		
		// Time animation
		if (this.nextManaBoostElement.dim.x < this.nextManaBoostWidthAim) {
			this.nextManaBoostElement.dim.x += this.speed / 120;
			if (this.nextManaBoostElement.dim.x > this.nextManaBoostWidthAim)
				this.nextManaBoostElement.dim.x = this.nextManaBoostWidthAim;
		}
		
		if (this.globalGameTime < 300)
			this.timerTimeElement.label = Text.formatMSS(this.globalGameTime);
		else if (this.globalGameTime != Integer.MAX_VALUE)
			this.timerTimeElement.label = "- " + (int)(this.globalGameTime - 300) + "s -";
		
		
	}

	@Override
	public void end() throws Throwable {
		
	}


	@SuppressWarnings("unchecked")
	public void finish(boolean victory) {
		this.timerTimeElement.label = victory ? "VICTORY" : "DEFEAT";
		this.engine.alive = false;
		
	}
	
	/*public static void generate(ClientGame game) {
		GameEngine<ClientGame> engine = new GameEngine<ClientGame>(
			null,
			game,
			Format.CLASSIC,
			
			Tower.class,
			Fighter.class,
			NewTargetAnim.class,
			ClientGame.MOUSE_GROUP_MARK,
			ClientGame.BAR_SLOT,
			ClientGame.TIMER_SLOT,
			Tower.CONTAINER_SLOT
		);
		engine.makeDrawn("Tower attack", java.awt.Color.BLACK);
		
		new Thread(() -> {
			engine.start();
		}).start();
	}*/

}











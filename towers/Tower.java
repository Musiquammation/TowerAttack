package towers;

import java.util.function.Function;

import gameengine.GameEngine;
import gameengine.data.animation.Animation;
import gameengine.data.net.Server;
import gameengine.data.tree.Tree;
import gameengine.data.tree.TreeBuilder;
import gameengine.drawing.Color;
import gameengine.elements.Bar;
import gameengine.elements.Container;
import gameengine.elements.Element;
import gameengine.elements.Empty;
import gameengine.elements.GivesToDraw;
import gameengine.elements.List;
import gameengine.elements.Radius;
import gameengine.elements.RectArea;
import gameengine.elements.Text;
import gameengine.event.Event;
import gameengine.event.elements.Events;
import gameengine.event.elements.LeftClickable;
import gameengine.event.elements.RightClickable;
import gameengine.event.elements.WheelClickable;
import gameengine.event.window.Mouse;
import gameengine.event.window.Keydown.Letter;
import gameengine.geometry.placement.Relative;
import gameengine.geometry.placement.TextAlign;
import gameengine.geometry.pos.Position;
import gameengine.shapes.Circle;
import gameengine.shapes.Shape;
import gameengine.timer.Delay;
import gameengine.timer.TimeUsor;
import gameengine.use.Game;
import gameengine.use.GameAction;
import towers.net.elements.ServTower;


public class Tower extends ServTower implements WheelClickable, GivesToDraw {
	private static final long serialVersionUID = -762393710474439086L;
	public static final Object CONTAINER_SLOT = new Object();
	
	private transient Container container;
	private transient final Relative allowedManaElement = new Relative(0, .9f, 1, .1f, new RectArea(ClientGame.MANA_COLOR));
	private transient Bar lifeBar = new Bar(null, new Position(TOWER_RADIUS, 20), () -> this.life, () -> LIFE, () -> Color.lifeColor(this.life, LIFE), () -> Color.ANTI_GREY, true);
	private transient Event openEvent;
	private transient boolean manaModification, qttModification;
	
	public Tower(ServTower t) {
		super(t.pos, t.player);
		this.life = t.life;
		this.allowedMana = t.allowedMana;
		this.mana = t.mana;
		// this.spawnControls = t.spawnControls;
	}
	
	
	public Tower(Position pos, boolean player) {
		super(pos, player);
	}
	
	protected Tower getThisTower() {
		return this;
	}
	
	
	
	public final class Line extends Empty implements LeftClickable, RightClickable {
		private static final long serialVersionUID = -3880601846342937529L;
		Event addEvent, remEvent;
		SpawnControl sc;
		
		Line(SpawnControl sc) {
			this.sc = sc;
		}
		
		
		
		@Override
		public void onLeftClick(GameEngine engine) throws Throwable {
			qttModification = true;
			
			sc.quantity++;
			if (sc.quantity > 99)
				sc.quantity = 99;
			
			sc.qttText.label = "x" + (sc.quantity < 10 ? "0" + sc.quantity : sc.quantity);
			
		}
		@Override
		public void onRightClick(GameEngine engine) throws Throwable {
			qttModification = true;
			sc.quantity--;
			
			if (sc.quantity < 0)
				sc.quantity = 0;
			
			sc.qttText.label = "x" + (sc.quantity < 10 ? "0" + sc.quantity : sc.quantity);
		}

		@Override
		public void onRemove(GameEngine e) throws Throwable {
			e.remove(addEvent);
			e.remove(remEvent);
		}
	}
	
		
	private class MyContainer extends Container implements GameAction<ClientGame> {
		private static final long serialVersionUID = -7583057024321472907L;
		
		public MyContainer(boolean camera, Tree<Relative> tree) {
			super(camera, tree);
		}
		
		@Override
		public void onAdd(GameEngine engine) throws Throwable {
			super.onAdd(engine);
			manaModification = false;
			qttModification = false;
		}
		
		@Override
		public void onRemove(GameEngine engine) throws Throwable {
			super.onRemove(engine);
			
			short index = (short) engine.getElements(Tower.class).indexOf(getThisTower());
			var c = ((ClientGame)engine.game).client;
			if (manaModification) {			
				c.addRun(() -> {
					c.writer.write(2);
					Server.writeShort(c.writer, index);
					Server.writeFloat(c.writer, allowedMana);
				});
			}
			
			
			if (qttModification) {
				c.addRun(() -> {
					c.writer.write(3);
					Server.writeShort(c.writer, index);
					
					for (var i : spawnControls)
						c.writer.write(i.quantity);
					
				});			
			}
		}

		@Override
		public boolean frame(ClientGame game) throws Throwable {
			if (game.engine.key.use(Letter.LEFT)) {
				manaModification = true;
				allowedMana -= game.speed / 200f;
				if (allowedMana < 0)
					allowedMana = 0;
			}
				
			if (game.engine.key.use(Letter.RIGHT)) {
				manaModification = true;
				allowedMana += game.speed / 200f;
				if (allowedMana > 1)
					allowedMana = 1;
			}
			
			allowedManaElement.dim.x = allowedMana;

			return game.engine.key.use(Letter.ESCAPE);
		}
	}
	

	
	@Override
	public boolean frame(Game game) throws Throwable {
		return false;
	}
	
	

	@Override
	public void onAdd(GameEngine e) throws Throwable {
		for (var i : ServerGame.FIGHTER_DECLARATIONS)
			this.spawnControls.add(new SpawnControl((byte) 0, i));
		
		// create spawnControls with already fighter declarations 
		this.openEvent = new Event(
			usedEngine ->
				(usedEngine.mouse.center.state == Mouse.MouseState.SIMPLE ||
					usedEngine.key.first(Letter.O)) &&
				this.player == ((ClientGame)usedEngine.game).gamePlayer &&
				Circle.isInRadius(usedEngine.mouse.gamePos, this.pos, this.dim.x * this.dim.x),
			usedEngine -> Events.runReact(WheelClickable.class, this, usedEngine),
			false
		);
		e.add(openEvent);
	}
	
	@Override
	public void onRemove(GameEngine e) throws Throwable {
		e.remove(openEvent);
	}
	
	
	public void addMain(GameEngine<ClientGame> engine) throws Throwable {
		{
			var e = engine.getElements(CONTAINER_SLOT);
			if (e != null && e.size() != 0)
				return;
		}
		
		List playedList = new List(false, new Empty(), false, .01f, .01f, .2f, .5f, .27f);
		
		for (SpawnControl i : this.spawnControls) {
			var t = new Text(i.declarator.name(), Color.WHITE, .3f, null, null, null);
			t.alignX = TextAlign.CENTER;
			t.alignY = TextAlign.CENTER;
			t.font = "arial";
			
			i.qttText = new Text("x" + (i.quantity < 10 ? "0" + i.quantity : i.quantity), Color.WHITE, 1, null, null, null);
			i.qttText.alignX = TextAlign.END;
			
			Line lineFont = new Line(i);
			i.line = lineFont;
			playedList.addLine(
				engine, .14f, lineFont,
				i.declarator.skin(null, null),
				t,
				i.qttText
			);
			
			engine.add(lineFont.addEvent = Events.LEFT_SIMPLE_CLICK.apply(lineFont, engine));
			engine.add(lineFont.remEvent = Events.RIGHT_SIMPLE_CLICK.apply(lineFont, engine));
		}
		
		
		
		// Grid fighterGrid = new Grid(false, new RectArea(Color.ANTI_GREY), .01f, .01f, 5, 5);
		
		
		
		
		MyContainer c = new MyContainer(false, new TreeBuilder<Relative>(
			new Relative(0, 0, 1, 1, new RectArea(new Position(GameEngine.SEMI_WIDTH(), GameEngine.SEMI_HEIGHT()), new Position(0, 0), ClientGame.TOWER_MENU_COLOR, false)),
			new TreeBuilder<Relative>(
				new Relative(0, 0, 1, .9f, new Empty())
			),
			new TreeBuilder<Relative>(
				this.allowedManaElement
			)
		).cast());
		

		var o = c.tree.getChild(0); 
		o.canHaveChildren();
		o.addChild(playedList.tree);
		playedList.tree.parent = o;
		
		
		
		
		Relative aimPos = engine.windowPosition(.1f);
		engine.add(new Animation(c.pos, aimPos.pos, 15));
		engine.add(new Animation(c.dim, aimPos.dim, 15));
		
		this.container = c;
		engine.add(CONTAINER_SLOT, c);
	}
	
	public void removeMain(GameEngine engine) throws Throwable {
		/*engine.add(new Animation(this.container.pos, new Position(GameEngine.SEMI_WIDTH(), GameEngine.SEMI_HEIGHT()), 60));
		engine.add(new Animation(this.container.dim, Position.ZERO, 60));
		engine.add(new Delay(60, () -> engine.remove(CONTAINER_SLOT, this.container)));*/
		
		engine.remove(CONTAINER_SLOT, this.container);
	}
	
	
	
	
	
	
	@Override
	public Shape[] draw() {
		return Radius.radiusShape(this.player ? PlayerTeam.NORTH : PlayerTeam.SOUTH, 2, (short)this.enemySum);
	}
	
	@Override
	public void onWheelClick(GameEngine engine) throws Throwable {
		this.addMain(engine);
	}
	
	
	
	
	

	@Override
	public Element[] givesToDraw() {
		this.lifeBar.pos = new Position(this.pos.x - this.lifeBar.dim.x/2, this.pos.y);
		
		return new Element[] {
			this.lifeBar
		};
	}
}
















package towers;

import java.io.Serializable;
import java.util.function.Function;

import gameengine.drawing.Color;
import gameengine.elements.Bar;
import gameengine.elements.CircleElement;
import gameengine.elements.Element;
import gameengine.elements.Element.Ingame;
import gameengine.elements.List.Stat;
import gameengine.elements.Radius;
import gameengine.geometry.Angle;
import gameengine.geometry.pos.Position;
import gameengine.shapes.Circle;
import gameengine.shapes.Rectangle;
import gameengine.shapes.Shape;
import gameengine.use.Game;
import gameengine.use.GameAction;
import towers.net.elements.ServTower;

public abstract class Fighter<Declarator extends Fighter.FighterDecl<?>> extends Ingame implements Element.UsingBar, GameAction<Game> {
	private static final long serialVersionUID = 2649019060583238508L;
	
	public static final String DECLARATION_FIELD_NAME = "DECLARATION";
	public static final float SIXTEENTH = 1/16f;
	
	public static Position[] wellPlace(Position[] points) {
		for (var i : points) {
			i.x *= SIXTEENTH;
			i.y *= SIXTEENTH;
		}
		
		return  points;
		
	}
	
	
	
	public static final float
		SLOW_SPEED = 10,
		GOOD_SLOW_SPEED = 22,
		AVERAGE_SPEED = 33,
		GOOD_FAST_SPEED = 45,
		FAST_SPEED = 70,
		
		SMALL_RADIUS = 300,
		AVERAGE_RADIUS = 700,
		LARGE_RADIUS = 1300,
		
		LITTLE = 100,
		MEDIUM = 250,
		BIG = 700
	;
	
	
	public transient Bar lifeBar = generateLifeBar();
	
	public Bar generateLifeBar() {
		return new Bar(
			null,
			new Position(0, 15f),
			() -> this.life,
			() -> this.fullLife,
			() -> Color.ANTI_GREY,
			() -> Color.lifeColor(this.life, this.fullLife),
			true
		);
	}
	
	@Stat
	public float life, fullLife, speed;
	public boolean player;
	
	// priority : {target, towerTarget, positionTarget}
	public transient Fighter<?> target;
	public transient ServTower towerTarget;
	public transient Position positionTarget;
	public final transient Declarator declarator;
	public final transient ServTower tower; 

	
	public Fighter(ServTower tower, boolean player, Declarator declarator, float upgrade) {
		super(tower.pos.randomArond(ServTower.TOWER_RADIUS));
		this.tower = tower;
		// this.id = id;
		this.player = player;
		this.declarator = declarator;
		this.speed = declarator.speed;
		this.life = this.fullLife = declarator.fullLife;
	}
	
	@Override
	public Bar[] bars() {
		lifeBar.dim.x = this.fullLife / 4;
		return this.life == this.fullLife ? new Bar[] {} : new Bar[] {lifeBar};
	}
	
	@Override
	public final Shape[] draw() {
		// return this.colorDraw(this.player ? PlayerTeam.NORTH : PlayerTeam.SOUTH);
		
		final Color color = this.player ? PlayerTeam.NORTH : PlayerTeam.SOUTH;
		var border = Circle.newFull(color);
		border.stroke = 5f;
		
		Shape font;
		try {
			font = ((FighterDecl<?>)this.getClass().getField(DECLARATION_FIELD_NAME).get(null)).drawnShape(color);
		} catch (IllegalArgumentException | IllegalAccessException | NoSuchFieldException | SecurityException e) {
			font = new Rectangle(Position.ZERO, Position.FULL, 0, color);
			e.printStackTrace();
		}
		
		font.pos = new Position(
			Angle.PI_INVERSE / 2,
			Angle.PI_INVERSE / 2
		);
		
		font.dim = new Position(
			1 - 2 * font.pos.x,
			1 - 2 * font.pos.y
		);
		
		
		
		
		return new Shape[] {
			Circle.newFull(ClientGame.FIGHTER_COLOR),
			font,
			border
		};
	}
	
	
	
	
	@Override
	public Element collision() {
		return new CircleElement(this.pos, this.dim.x, null, true);
	}
	
	
	public abstract Shape[] colorDraw(Color color);
	
	@Override
	public abstract Position dim();
	
	public void clientFrame(ClientGame g) {}
	
	
	public boolean canBeHit(float damages, Fighter<?> aggressor) {
		return true;
	}
	
	public final void hitBy(float damages, Fighter<?> aggressor) {
		if (this.player == aggressor.player)
			throw new IllegalArgumentException("The aggressor cannot be in the same player team than this player");
		
		if (this.canBeHit(damages, aggressor))
			this.life -= damages;
	}
	
	public boolean moveTo(Element t, float speed, float dist) {
		var c = this.getCenter();
		var tc = t.getCenter();
		if (c.distance(tc) < dist * dist) {
			this.pos.add(
				c.lock(tc),
				speed
			);
			return true;
		} else {
			return false;
		}
	}
	
	public void moveTo(Element t, float speed) {
		this.pos.add(
			this.getCenter().lock(t.getCenter()),
			speed
		);
	}
	
	public float attack(boolean isTower, float attackCouldown, float speedAttack, float gameSpeed, float damages, ServerGame game) {
		if (attackCouldown == -1) {
			attackCouldown = speedAttack;
		} else {
			attackCouldown -= gameSpeed;
			if (attackCouldown < 0) {
				attackCouldown += speedAttack;
				if (isTower)
					towerTarget.hitBy(damages, game);
				else
					target.hitBy(damages, this);
			}
		}
		return attackCouldown;
	}
	
	
	
	@Override
	public boolean frame(Game g) throws Throwable {
		if (g instanceof ServerGame) {
			var game = (ServerGame)g;
			if (this.positionTarget == null) {
				if (this.target != null && this.target.player == this.player)
					this.target = null;
				
				else if (this.towerTarget != null && this.towerTarget.player == this.player)
					this.towerTarget = null;
				
				
				if (this.target == null) {
					// search a target
					@SuppressWarnings("unchecked")
					Fighter<?> t = (Fighter<?>)game.engine.getNearest(
						Fighter.class,
						this.getCenter(),
						(Function<Element, Boolean>)e -> {
							return ((Fighter<?>)e).player != this.player;
						},
						0,
						this.declarator.enemySearchRadius
					);
					
					if (t != null) {
						this.target = t;
						game.engine.add(NewTargetAnim.class, new NewTargetAnim(t, this));
					}
				
				} else if (this.target.life <= 0f) {
					// target dead
					this.target = null;
				}
				
				// search a tower to attack
				if (this.target == null) {
					@SuppressWarnings("unchecked")
					ServTower tower = (ServTower)game.engine.getNearest(
						ServTower.class,
						this.getCenter(),
						e -> ((ServTower)e).player != this.player,
						0,
						this.declarator.enemySearchRadius
					);
					
					if (tower != null && tower.player != this.player)
						this.towerTarget = tower;
				
				}
				
				// run the great behavior
				if (this.target != null)
					this.toTarget(game);
				else if (this.towerTarget != null)
					this.toTower(game);
				else
					this.toVoid(game);
			} else {
				this.toPoint(game);
			}
			
			
			return life <= 0;
		
		} else {
			clientFrame((ClientGame)g);
			return false;
		}
		
		
		
	}
	
	public final void removeAllTargets() {
		this.target = null;
		this.towerTarget = null;
		this.positionTarget = null;
	}
	
	
	public abstract void toTarget(ServerGame game) throws Throwable;
	public abstract void toTower(ServerGame game) throws Throwable;
	
	public void toPoint(ServerGame game) throws Throwable {
		Position dir = getCenter().lock(this.positionTarget);
		
		this.pos.add(dir, this.speed * game.speed);
		if (getCenter().distance(this.positionTarget) < 200)
			this.positionTarget = null;
	}
	
	public void toVoid(ServerGame game) throws Throwable {
		if (this.player)
			this.pos.y -= game.speed * this.speed;			
		else
			this.pos.y += game.speed * this.speed;	
	}
	
	/*
	@Override
	public void toPoint(ServerGame game) {
		
	}
	
	@Override
	public void toVoid(ServerGame game) {
		
	}
	
	
	@Override
	public void toTarget(ServerGame game) {
		
	}

	@Override
	public void toTower(ServerGame game) {
		
	}
	*/
	
	public String name() {
		return this.getClass().getSimpleName();
	}
	
	
	
	
	public static abstract class FighterDecl<T extends Fighter<?>> implements Serializable {
		private static final long serialVersionUID = -3381647425868373154L;
		
		@Stat("life")
		public final float fullLife;
		
		@Stat("enemy search radius")
		public final float enemySearchRadius;
		
		@Stat
		public final float speed;
		
		@Stat
		public final float manaPrice;
		
		/*@Stat("number of targets")
		public final byte targetNumber;*/
		
		public FighterDecl(float fullLife, float speed, float manaPrice, float enemySearchRadius) {
			this.fullLife = fullLife;
			this.manaPrice = manaPrice;
			this.speed = speed;
			this.enemySearchRadius = enemySearchRadius;
		}
		
		public abstract String name();
		public abstract T generate(ServTower tower, float upgrade) throws CloneNotSupportedException;
		
		public final Element skin(Position pos, Position dim) {
			return new Element(pos, dim) {
				private static final long serialVersionUID = -7427170171023455028L;

				@Override
				public boolean camera() {
					return false;
				}
				
				@Override
				public Shape[] draw() {
					return new Shape[] {drawnShape(ClientGame.WINDOW_COLOR)};
				}
			};
		}
		
		// to define
		public Shape drawnShape(Color color) {
			return new Rectangle(Position.ZERO, Position.FULL, 0, color);
		}
	}
	
	
	
	
	public static class NewTargetAnim extends Radius implements GameAction<Game> {
		private static final long serialVersionUID = 7883355491592777825L;
		public final Fighter<?> target;
		
		public NewTargetAnim(Fighter<?> target, Fighter<?> aggressor) {
			super(target.getCenter(), (float)Math.sqrt(target.getCenter().distance(aggressor.getCenter())), aggressor.player ? PlayerTeam.NORTH : PlayerTeam.SOUTH);
			this.target = target;
		}
		
		@Override
		public Shape[] draw() {
			return new Shape[] {Radius.circleShape(color)};
		}
		
		
		@Override
		public boolean frame(Game game) throws Throwable {
			this.setRadius(this.getRadius() - game.speed * (float)Math.sqrt(this.getRadius()) / 10f);
			this.pos = this.target.getCenter();	
			return this.getRadius() <= 0;
		}
	}

	
}



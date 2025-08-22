package towers.fighters;

import java.awt.BasicStroke;
import java.awt.Graphics2D;
import java.util.LinkedList;

import gameengine.drawing.Color;
import gameengine.elements.Bar;
import gameengine.elements.Element;
import gameengine.elements.List.Stat;
import gameengine.geometry.pos.Point;
import gameengine.geometry.pos.Position;
import gameengine.shapes.Circle;
import gameengine.shapes.Shape;
import towers.ClientGame;
import towers.Fighter;
import towers.ServerGame;
import towers.net.elements.ServTower;

public class Coward extends Fighter<Coward.CowardDecl> {
	private static final long serialVersionUID = -7183023260520957069L;
	
	public static final float FULL_LIFE = 500;
	public static final float SPEED = Fighter.FAST_SPEED;
	public static final float MANA_PRICE = 1500;
	public static final float ENEMY_SEARCH_RADIUS = Fighter.AVERAGE_RADIUS;
	
	public static final CowardDecl DECLARATION = new CowardDecl(); 
	
	
	private transient float shieldActivationCouldown = -1;
	private float damages;
	private final float maxDamages; // for the client
	private float shieldProtectionCouldown = -1;
	
	private final transient LinkedList<Element> hitElements = new LinkedList<>();
	
	public Coward(ServTower tower, boolean player, CowardDecl declarator, float upgrade) {
		super(tower, player, declarator, upgrade);
		this.damages = declarator.startDamages;
		this.maxDamages = declarator.maxDamages;
	}
	
	
	@Override
	public Shape[] colorDraw(Color color) {
		return new Shape[] {Circle.newFull(
			this.shieldProtectionCouldown == -1 ? color : new Color(color, 10) 
		)};
	}

	@Override
	public Position dim() {
		return new Position(Fighter.MEDIUM, Fighter.MEDIUM);
	}

	
	@Override
	public boolean canBeHit(float damages, Fighter<?> aggressor) {
		if (this.shieldProtectionCouldown == -1 && this.shieldActivationCouldown == -1) {
			this.shieldActivationCouldown = this.damages * this.declarator.actionShieldDelayCoef;
			return true;
		}
		
		return false;
	}
	
	private void behavior(ServerGame game) {
		if (this.shieldProtectionCouldown == -1) {
			if (this.shieldActivationCouldown == -1) {
				if (this.damages != this.declarator.maxDamages)
					this.damages += game.speed * this.declarator.damagesUpgrade;
				
				if (this.damages > this.declarator.maxDamages)
					this.damages = this.declarator.maxDamages;			
				
			} else {
				this.shieldActivationCouldown -= game.speed;
				if (this.shieldActivationCouldown <= 0) { // activates its shield
					this.shieldActivationCouldown = -1;
					this.shieldProtectionCouldown = this.declarator.protectionDuration;
				}
			}
		} else {
			this.shieldProtectionCouldown -= game.speed;
			
			for (var i : game.engine.inRange(Fighter.class, this.getCenter(), this.declarator.attackRadius)) {
				var f = (Fighter<?>)i;
				if (f.player != this.player && !this.hitElements.contains(i)) {
					this.hitElements.addFirst(f);
					f.hitBy(this.damages, this);
				}
			}
			
			for (var i : game.engine.inRange(ServTower.class, this.getCenter(), this.declarator.attackRadius)) {
				var t = ((ServTower)i);
				if (t.player != this.player && !this.hitElements.contains(i)) {
					this.hitElements.addFirst((Element)i);
					t.hitBy(this.damages, game);
				}
			}
			
			if (this.shieldProtectionCouldown < 0) { // removes its shield
				this.shieldProtectionCouldown = -1;
				this.damages = this.declarator.startDamages;
			}
		}
	}
	
	
	@Override
	public void toPoint(ServerGame game) throws Throwable {
		super.toPoint(game);
		behavior(game);
	}
	
	@Override
	public void toVoid(ServerGame game) throws Throwable {
		super.toVoid(game);
		behavior(game);
	}
	
	@Override
	public void toTarget(ServerGame game) {
		if (this.shieldProtectionCouldown == -1) {
			if (this.target.distance(this) < this.declarator.distanceSheildActivation * this.declarator.distanceSheildActivation)
				this.shieldProtectionCouldown = this.damages * this.declarator.actionShieldDelayCoef;
			else
				this.moveTo(this.target, this.speed * game.speed);
		}
		
		behavior(game);	
	}

	@Override
	public void toTower(ServerGame game) {
		if (this.shieldProtectionCouldown == -1) {
			if (this.towerTarget.distance(this) < this.declarator.distanceSheildActivation * this.declarator.distanceSheildActivation)
				this.shieldProtectionCouldown = this.damages * this.declarator.actionShieldDelayCoef;
			else
				this.moveTo(this.towerTarget, this.speed * game.speed);
		}
		
		behavior(game);
	}
	
	@Override
	public void clientFrame(ClientGame g) {
		
	}
	
	@Override
	public Bar[] bars() {
		var array = super.bars();
		Bar[] ret = new Bar[array.length + 1];
		System.arraycopy(array, 0, ret, 0, array.length);
		ret[array.length] = new Bar(
			null,
			new Position(200, 15),
			() -> this.maxDamages - this.damages,
			() -> this.maxDamages, 
			() -> Color.YELLOW, 
			() -> new Color(Color.YELLOW, 60),
			true
		);
		
		return ret;
	}
	
	
	public static class CowardDecl extends Fighter.FighterDecl<Coward> {

		private static final long serialVersionUID = 5599502464036147208L;

		@Stat("start damages")
		public float startDamages = 100;
		
		public float damagesUpgrade = .15f;
		
		@Stat("damages upgrade (/sec)")
		public float damagesUpdradeStat() {
			return this.damagesUpgrade * 60;
		}
		
		@Stat("maximum damages")
		public float maxDamages = 1500;
		
		@Stat("activation shield delay (frame/damages)")
		public float actionShieldDelayCoef = 1; // 1 frame by damages
		
		public short protectionDuration = 180;
		
		@Stat("attack radius")
		public float attackRadius = Fighter.AVERAGE_RADIUS;

		@Stat("protection duration")
		public short protectionDurationStat() {
			return (short) (this.protectionDuration / 60);
		}
		
		@Stat("distance sheild direct activation")
		public float distanceSheildActivation = 10;
		
		
		public CowardDecl() {
			super(FULL_LIFE, SPEED, MANA_PRICE, ENEMY_SEARCH_RADIUS);
		}
		
		@Override
		public String name() {
			return Coward.class.getSimpleName();
		}

		@Override
		public Coward generate(ServTower tower, float upgrade) throws CloneNotSupportedException {
			return new Coward(tower, tower.player, this, upgrade);
		}
		
		@Override
		public Shape drawnShape(Color color) {
			return new Shape(color) {
				private static final long serialVersionUID = 3456892503593255463L;
				
				private static final Position[] POINTS = Fighter.wellPlace(new Position[] {
					// border circle
					new Position( 0,  0),
					new Position(16, 16),
					
					// protected circles
					new Position( 4,  4),
					new Position( 6,  6),
					
					new Position(10, 10),
					new Position(12, 12),
					
					new Position(10,  4),
					new Position(12,  6),
					
					new Position( 4, 10),
					new Position( 6, 12),
				});
				
				
				@Override
				public Position[] drawPoints() {
					return POINTS;
				}
				
				@Override
				public void draw(Point[] points, Graphics2D g) {
					g.setColor(this.color.awt());
					
					// border circle
					short angle = 22;
					short
						x = points[0].x,
						y = points[0].y,
						sizeX = (short)(points[1].x - x),
						sizeY = (short)(points[1].y - y);

					g.setStroke(new BasicStroke(sizeX / 128f));
					
					for (byte i = 0; i < 4; i++) {
						g.drawArc(x, y, sizeX, sizeY, angle, 45);
						angle += 90;
					}
					
					// protected circles
					for (byte i = 2; i < POINTS.length; i++) {
						x = points[i].x;
						y = points[i].y;
						i++;
						g.fillOval(x, y, (short)(points[i].x - x), (short)(points[i].y - y));
					}
					
				}
				
				@Override
				public Position[] collPoints() {
					return Circle.POINTS;
				}
			};
		}

	}

}

package towers.fighters;

import java.awt.Graphics2D;

import gameengine.drawing.Color;
import gameengine.elements.Element;
import gameengine.elements.List.Stat;
import gameengine.elements.RectArea;
import gameengine.geometry.pos.Point;
import gameengine.geometry.pos.Position;
import gameengine.geometry.pos.Position3D;
import gameengine.shapes.Circle;
import gameengine.shapes.Shape;
import towers.Fighter;
import towers.ServerGame;
import towers.net.elements.ServTower;

public class Parasite extends Fighter<Parasite.ParasiteDecl> {
	private static final long serialVersionUID = -4168691978575172012L;
	
	public static final float FULL_LIFE = 350;
	public static final float SPEED = Fighter.GOOD_FAST_SPEED;
	public static final float MANA_PRICE = 500;
	public static final float ENEMY_SEARCH_RADIUS = Fighter.SMALL_RADIUS;

	public static final ParasiteDecl DECLARATION = new ParasiteDecl(); 
	
	public float attackCouldown = -1;
	private byte state = 3;
	public boolean jumping = false;
	private final Position3D p;
	
	public Parasite(ServTower tower, boolean player, ParasiteDecl declarator, float upgrade) {
		super(tower, player, declarator, upgrade);
		this.p =  new Position3D(this.pos, 0);
		this.pos = this.p;
	}

	@Override
	public Shape[] colorDraw(Color color) {
		return new Shape[] {Circle.newFull(color)};
	}

	@Override
	public Position dim() {
		return new Position(Fighter.LITTLE, Fighter.LITTLE);
	}

	@Override
	public void toTarget(ServerGame game) {
		this.attack(false, game);
	}

	@Override
	public void toTower(ServerGame game) {
		this.attack(true, game);
	}
	
	public void toVoid(ServerGame game) throws Throwable {
		this.state = 3;
		super.toVoid(game);
	}
	
	@Override
	public void toPoint(ServerGame game) throws Throwable {
		this.state = 3;
		super.toPoint(game);
	}
	
	
	public void attack(boolean isTower, ServerGame game) {
		var c = this.getCenter();
		Position tc;
		if (isTower)
			tc = this.towerTarget.getCenter();
		else
			tc = this.target.getCenter();
		
		float dist = c.distance(tc);
		
		
		if (this.state == 3) { // parasite is moving to the target
			if (dist < this.declarator.minJumpRadius * this.declarator.minJumpRadius) // check if it can jump on
				this.state = 1;
			
		} else if (this.state == 1) { // parasite in jumping
			if (dist < this.declarator.attackRadius * this.declarator.attackRadius) // check if if can go down
				this.state = 0;
		}
		
		
		
		if (this.state == 2) { // attack
			this.attackCouldown = this.attack(isTower, this.attackCouldown, this.declarator.speedAttack, game.speed, this.declarator.damages, game);
			
		} else {
			this.attackCouldown = -1;
			if (this.state == 3) { // move to the target
				moveTo(isTower ? this.towerTarget : this.target, game.speed * this.declarator.speed);
			
			} else if (this.state == 1) { // jump on target
				moveTo(isTower ? towerTarget : target, game.speed * this.declarator.jumpSpeed);
				this.p.z += game.speed / 10;
				
			} else { // 0: go down on target
				this.p.z -= game.speed / 2;
				if (this.p.z < 0) {
					this.p.z = 0;
					this.state = 2;
					
					if (isTower)
						this.towerTarget.hitBy(this.declarator.jumpDamages, game);
					else
						this.target.hitBy(this.declarator.jumpDamages, this);
					
				}
			}
		}
	}
	
	
	public static class ParasiteDecl extends Fighter.FighterDecl<Parasite> {

		private static final long serialVersionUID = -7985806087964873157L;
		
		@Stat("jump speed")
		public float jumpSpeed = Fighter.FAST_SPEED * 1.5f;
		
		public float damages = 100;
		
		@Stat("jump damages")
		public float jumpDamages = 400;
		
		@Stat("minimal jump radius")
		public float minJumpRadius = 50;
		
		public float attackRadius = 8;
		
		@Stat("speed attack")
		public float speedAttack = .5f; // 2 in 1s
		
		
		public ParasiteDecl() {
			super(FULL_LIFE, SPEED, MANA_PRICE, ENEMY_SEARCH_RADIUS);
		}
		
		
		@Override
		public String name() {
			return Parasite.class.getSimpleName();
		}
		
		@Override
		public Parasite generate(ServTower tower, float upgrade) throws CloneNotSupportedException {
			return new Parasite(tower, tower.player, this, upgrade);
		}
		
		@Override
		public Shape drawnShape(Color color) {
			return new Shape(color) {
				private static final long serialVersionUID = -9009610165689217263L;
				
				private static final Position[] POINTS = Fighter.wellPlace(new Position[] {
					// horizontal ellipse
					new Position( 0,  6.5f),
					new Position(16,  9.5f),
					
					// vertical ellipse
					new Position(6.5f,  0),
					new Position(9.5f, 16),
					
					// center circle
					new Position(3.5f,  3.5f),
					new Position(12.5f, 12.5f),
				});
				
				
				
				@Override
				public Position[] drawPoints() {
					return POINTS;
				}
				
				@Override
				public void draw(Point[] points, Graphics2D g) {
					g.setColor(this.color.awt());
					
					
					for (byte n = 0; n < POINTS.length; n++) {
						short x = points[n].x;
						short y = points[n].y;
						n++;
						short sizeX = (short)(points[n].x - x);
						short sizeY = (short)(points[n].y - y);
						
						g.fillOval(x, y, sizeX, sizeY);
						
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

package towers.fighters;

import java.awt.BasicStroke;
import java.awt.Graphics2D;
import java.util.ArrayList;

import gameengine.GameEngine;
import gameengine.drawing.Color;
import gameengine.elements.Element;
import gameengine.elements.RectArea;
import gameengine.elements.List.Stat;
import gameengine.geometry.pos.Point;
import gameengine.geometry.pos.Position;
import gameengine.shapes.Circle;
import gameengine.shapes.Shape;
import towers.Fighter;
import towers.Munition;
import towers.ServerGame;
import towers.net.elements.ServTower;

public class Gunner extends Fighter<Gunner.GunnerDecl> {
	private static final long serialVersionUID = 1L;

	public static final float
		MANA_PRICE = 600,
		LIFE = 400,
		ENEMY_SEARCH_RADIUS = Fighter.LARGE_RADIUS,
		SPEED = Fighter.AVERAGE_SPEED;

	public static final GunnerDecl DECLARATION = new GunnerDecl();
	
	
	public float attackCouldown;
	
	public Gunner(ServTower tower, boolean player, GunnerDecl declarator, float upgrade) {
		super(tower, player, declarator, upgrade);
		this.attackCouldown = declarator.attackCouldown;
		
	}

	@Override
	public Shape[] colorDraw(Color color) {
		return new Shape[] {Circle.newFull(color)};
	}


	@Override
	public Position dim() {
		return new Position(Fighter.MEDIUM, Fighter.MEDIUM);
	}

	@Override
	public void toVoid(ServerGame game) throws Throwable {
		super.toVoid(game);
		this.attackCouldown = this.declarator.attackCouldown;
	}
	
	@Override
	public void toPoint(ServerGame game) throws Throwable {
		super.toPoint(game);
		this.attackCouldown = this.declarator.attackCouldown;
	}
	
	private void attack(boolean isTower, ServerGame game) throws Throwable {
		this.attackCouldown -= game.speed;
		if (this.attackCouldown <= 0) {
			this.attackCouldown += this.declarator.attackCouldown;
			game.engine.add(Munition.class, new GunnerMunition(this));
			
		}
	}
	
	@Override
	public void toTarget(ServerGame game) throws Throwable {
		this.attack(false, game);
	}


	@Override
	public void toTower(ServerGame game) throws Throwable {
		this.attack(true, game);	
	}
	
	
	public static class GunnerMunition extends Munition {
		private static final long serialVersionUID = -3925515757021395630L;

		public final Gunner gunner;
		public float lifeDuration;
		public final Position dir;
		
		public GunnerMunition(Gunner gunner) {
			super(gunner.getCenter());
			this.gunner = gunner;
			this.lifeDuration = gunner.declarator.munitionDuration;
			
			if (gunner.towerTarget == null)
				this.dir = this.gunner.getCenter().lock(gunner.target.getCenter());
			else
				this.dir = this.gunner.getCenter().lock(gunner.towerTarget.getCenter());
			
		}

		@SuppressWarnings("unchecked")
		@Override
		public boolean frame(ServerGame game) throws Throwable {
			this.pos.add(this.dir, this.gunner.declarator.munitionSpeed * game.speed);
			
			for (var i : (ArrayList<Fighter<?>>)game.engine.getElements(Fighter.class)) {
				if (i.player != this.gunner.player && GameEngine.collision(this, i)) {
					i.hitBy(this.gunner.declarator.damages, this.gunner);
					return true;
				}
			}
			
			this.lifeDuration -= game.speed;
			return this.lifeDuration <= 0;
		}

		@Override
		public Position dim() {
			return new Position(10, 10);
		}
		
		@Override
		public Shape[] draw() {
			return new Shape[] {
				Circle.newFull(Color.GREEN)
			};
		}
		
	}
	
	public static class GunnerDecl extends Fighter.FighterDecl<Gunner> {

		private static final long serialVersionUID = 1L;

		@Stat
		public float damages = 150;
		
		@Stat("munition speed")
		public float munitionSpeed = 2;
		
		@Stat("attack couldown")
		public short attackCouldown = 30;
		
		public short munitionDuration = 600;
		
		@Stat("munition attacking duration")
		public short munitionDuration() {
			return (short) (this.munitionDuration / 60);
		}
		
		public GunnerDecl() {
			super(LIFE, SPEED, MANA_PRICE, ENEMY_SEARCH_RADIUS);
		}

		@Override
		public String name() {
			return Gunner.class.getSimpleName();
		}
		
		@Override
		public Gunner generate(ServTower tower, float upgrade) throws CloneNotSupportedException {
			return new Gunner(tower, tower.player, this, upgrade);
		}
		
		@Override
		public Shape drawnShape(Color color) {
			return new Shape(color) {
				private static final long serialVersionUID = -5135618081446882799L;
				
				private static final Position[] POINTS = Fighter.wellPlace(new Position[] {
					// left corner
					new Position( 5,  6),
					new Position( 0,  8),
					new Position( 5, 10),
					
					// right corner
					new Position(11,  6),
					new Position(16,  8),
					new Position(11, 10),
					
					// top corner
					new Position( 6,  5),
					new Position( 8,  0),
					new Position(10,  5),
					
					// bottom corner
					new Position( 6, 11),
					new Position( 8, 16),
					new Position(10, 11),
				});

				
				@Override
				public Position[] drawPoints() {
					return POINTS;
				}
				
				@Override
				public void draw(Point[] points, Graphics2D g) {
					g.setColor(this.color.awt());
										
					int[] x = new int[3];
					int[] y = new int[3];
					
					for (byte i = 0; i < 12;) {
						for (byte j = 0; j < 3; j++) {
							x[j] = points[i].x;
							y[j] = points[i].y;
							i++;
						}
						
						g.fillPolygon(x, y, 3);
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

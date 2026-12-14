/*******************************************************************************
 * @author Reika Kalseki
 *
 * Copyright 2017
 *
 * All rights reserved.
 * Distribution of the software in any form is only allowed with
 * explicit, prior permission from the owner.
 ******************************************************************************/
package Reika.ChromatiCraft.World.Dimension.Structure.Water;

import java.awt.Point;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.Random;
import java.util.Set;

import net.minecraftforge.common.util.ForgeDirection;

import Reika.DragonAPI.Libraries.ReikaDirectionHelper;
import Reika.DragonAPI.Libraries.Java.ReikaArrayHelper;
import Reika.DragonAPI.Libraries.Java.ReikaJavaLibrary;


public class WaterPath {

	final Point startLoc;
	final Point endLoc;
	private final int centerOffset;
	private final int totalGridSize;

	private final HashSet<Point> visitedCells = new HashSet();
	final LinkedList<Point> solution = new LinkedList();

	final HashSet<ForgeDirection>[][] lockSides;
	final int[][] solutionIndices;

	public WaterPath(int sx, int sz, int ex, int ez, int size, boolean centered) {
		startLoc = new Point(sx, sz);
		endLoc = new Point(ex, ez);
		centerOffset = centered ? size : 0;
		totalGridSize = centered ? size*2+1 : size;
		lockSides = new HashSet[totalGridSize][totalGridSize];
		solutionIndices = new int[totalGridSize][totalGridSize];
		for (int i = 0; i < totalGridSize; i++) {
			for (int k = 0; k < totalGridSize; k++) {
				lockSides[i][k] = new HashSet();
				solutionIndices[i][k] = -1;
			}
		}
		visitedCells.add(startLoc);
		visitedCells.add(endLoc);
	}

	public void genPath(Random rand, double factor) {
		ArrayList<Point> li = this.generateShortestPath();
		if (factor > 0) {
			int n = totalGridSize-li.size();
			int maxExtrusions = factor >= 1 ? Integer.MAX_VALUE : Math.max(1, (int)Math.round(n*n*0.333*factor));
			int extrusions = 0;
			boolean flag = true;
			while (flag && extrusions < maxExtrusions) {
				flag = false;
				ArrayList<Integer> indicesToTry = ReikaJavaLibrary.makeIntListFromArray(ReikaArrayHelper.getLinearArray(li.size()-1)); //-1 since cannot do from last point
				while (!indicesToTry.isEmpty() && !flag) {
					int idx = indicesToTry.remove(rand.nextInt(indicesToTry.size()));
					Point p1 = li.get(idx);
					Point p2 = li.get(idx+1);
					ForgeDirection dir = ReikaDirectionHelper.getDirectionBetween(p1, p2);
					dir = ReikaDirectionHelper.getLeftBy90(dir);
					flag = this.tryExtendPath(rand, factor, p1, p2, idx, li, dir);
					if (!flag) {
						dir = dir.getOpposite();
						flag = this.tryExtendPath(rand, factor, p1, p2, idx, li, dir);
					}
				}
				if (flag)
					extrusions++;
			}
		}
		for (int i = 0; i < li.size()-1; i++) {
			Point p1 = li.get(i);
			Point p2 = li.get(i+1);
			ForgeDirection dir = ReikaDirectionHelper.getDirectionBetween(p1, p2);
			lockSides[p1.x+centerOffset][p1.y+centerOffset].add(dir);
			lockSides[p2.x+centerOffset][p2.y+centerOffset].add(dir.getOpposite());
			solutionIndices[p1.x+centerOffset][p1.y+centerOffset] = i;
			solutionIndices[p2.x+centerOffset][p2.y+centerOffset] = i+1;
		}
		solution.addAll(li);
	}

	private boolean tryExtendPath(Random rand, double factor, Point p1, Point p2, int idx, ArrayList<Point> li, ForgeDirection dir) {
		if (this.canStepTo(p1, dir, 1, false) && this.canStepTo(p2, dir, 1, false)) {
			int dist = 0;
			boolean flag2 = true;
			while (flag2) {
				flag2 = false;
				dist++;
				if (this.canStepTo(p1, dir, dist, false) && this.canStepTo(p2, dir, dist, false)) {
					flag2 = true;
				}
			}
			int maxDist = dist-1;
			if (factor < 1 && maxDist > 1) {
				int cap = Math.max(1, (int)Math.round(maxDist*factor));
				maxDist = cap == 1 ? 1 : 1+rand.nextInt(cap);
			}
			ArrayList<Point> inject = new ArrayList();
			for (int i = maxDist; i > 0; i--) {
				inject.add(0, new Point(p1.x+dir.offsetX*i, p1.y+dir.offsetZ*i));
				inject.add(new Point(p2.x+dir.offsetX*i, p2.y+dir.offsetZ*i));
			}
			visitedCells.addAll(inject);
			li.addAll(idx+1, inject);
			return true;
		}
		return false;
	}

	private ArrayList<Point> generateShortestPath() {
		int dx = endLoc.x-startLoc.x;
		int dz = endLoc.y-startLoc.y;
		Point p = startLoc;
		ArrayList<Point> li = new ArrayList();
		li.add(p);
		while (dx != 0) {
			p = this.stepTo(p, dx > 0 ? ForgeDirection.EAST : ForgeDirection.WEST);
			li.add(p);
			dx = (int)Math.signum(dx)*(Math.abs(dx)-1);
		}
		while (dz != 0) {
			p = this.stepTo(p, dz > 0 ? ForgeDirection.SOUTH : ForgeDirection.NORTH);
			li.add(p);
			dz = (int)Math.signum(dz)*(Math.abs(dz)-1);
		}
		return li;
	}

	private boolean canStepTo(Point from, ForgeDirection dir, int dist, boolean allowRevisit) {
		Point to = new Point(from.x+dir.offsetX*dist, from.y+dir.offsetZ*dist);
		return to.x >= -centerOffset && to.x < totalGridSize-centerOffset && to.y >= -centerOffset && to.y < totalGridSize-centerOffset && (allowRevisit || !visitedCells.contains(to));
	}

	private Point stepTo(Point from, ForgeDirection dir) {
		Point to = new Point(from.x+dir.offsetX, from.y+dir.offsetZ);
		visitedCells.add(to);
		return to;
	}

	public LinkedList<Point> getSolution() {
		return new LinkedList(solution);
	}

	@Override
	public String toString() {
		return solution.size()+": "+solution.toString();
	}

	public boolean startsAt(Point p) {
		return startLoc.equals(p);
	}

	public boolean endsAt(Point p) {
		return endLoc.equals(p);
	}

	public Set<ForgeDirection> getConnections(int x, int y) {
		return Collections.unmodifiableSet(lockSides[x][y]);
	}

	public int getIndex(int x, int y) {
		return solutionIndices[x][y];
	}

}

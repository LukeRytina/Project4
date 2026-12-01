import java.io.FileNotFoundException;
import java.io.IOException;

import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.File;
import java.util.List;
import javax.imageio.ImageIO;
import javax.swing.*;
import org.openstreetmap.gui.jmapviewer.Coordinate;
import org.openstreetmap.gui.jmapviewer.JMapViewer;
import org.openstreetmap.gui.jmapviewer.MapPolygonImpl;
import org.openstreetmap.gui.jmapviewer.OsmTileLoader;


public class Driver {
	
	// Declare class data
	private static JMapViewer mapViewer;
	private static JComboBox<String> timeBox;
	private static JCheckBox stopsBox;
	private static JButton playButton;
	private static Timer timer;
	private static IconMarker raccoon;
	private static Image raccoonImage;
	private static final String PLACEHOLDER = "Animation Time";
	private static final int FRAME_DELAY = 15;
	
	

    public static void main(String[] args) throws FileNotFoundException, IOException {
    	raccoonImage = ImageIO.read(new File("raccoon.png"));

    	// Read file and call stop detection
    	TripPoint.readFile("triplog.csv");
    	TripPoint.h1StopDetection();
    	
    	// Set up frame, include your name in the title
    	JFrame frame = new JFrame("Project 4 - Luke Rytina");
    	frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
    	frame.setSize(900, 700);
    	frame.setLayout(new BorderLayout());
        
        // Set up Panel for input selections
        JPanel topPanel = new JPanel(new FlowLayout(FlowLayout.CENTER));
    	
        // Play Button
         playButton = new JButton("Play");
    	
        // CheckBox to enable/disable stops
        stopsBox = new JCheckBox("Include Stops");
        stopsBox.setSelected(false);
    	
        // ComboBox to pick animation time
         String[] options = {PLACEHOLDER, "15", "30", "60", "90"};
         timeBox = new JComboBox<>(options);
    	
        // Add all to top panel
        topPanel.add(timeBox);
        topPanel.add(stopsBox);
        topPanel.add(playButton);
        
        // Set up mapViewer
        mapViewer = new JMapViewer();
        OsmTileLoader loader = new OsmTileLoader(mapViewer);
        loader.headers.put("User-Agent", "Project4-LukeRyrina/1.0 (class project)");
        mapViewer.setTileLoader(loader);
        frame.add(topPanel, BorderLayout.NORTH);
        frame.add(mapViewer, BorderLayout.CENTER);
        
        // Add listeners for GUI components
        playButton.addActionListener(new ActionListener() {
        	@Override
        	public void actionPerformed(ActionEvent e) {
        		String c = (String) timeBox.getSelectedItem();
        		if(PLACEHOLDER.equals(c)) {
        			JOptionPane.showMessageDialog(frame, "Select a time.");
        			return;
        		}
        		animate(Integer.parseInt(c), stopsBox.isSelected());
        	}
        });

        // Set the map center and zoom level
        List<TripPoint> all = TripPoint.getTrip();
        double minLon = Double.MAX_VALUE;
        double maxLon = -Double.MAX_VALUE;
        double minLat = Double.MAX_VALUE;
        double maxLat = -Double.MAX_VALUE;
        
        for(int i = 0; i < all.size(); i++) {
        	TripPoint point = all.get(i);
        	minLon = Math.min(minLon, point.getLon());
        	maxLon = Math.max(maxLon, point.getLon());
        	minLat = Math.min(minLat, point.getLat());
        	maxLat = Math.max(maxLat, point.getLat());
        	
        }
        
        Coordinate center = new Coordinate((minLat + maxLat) / 2, (minLon + maxLon) / 2);
        mapViewer.setDisplayPosition(center, 6);
        frame.setVisible(true);
    }
    
    
    // Animate the trip based on selections from the GUI components
    private static Coordinate toCoord(TripPoint p) {
    	return new Coordinate(p.getLat(), p.getLon());
    }
    
    private static void animate(int seconds, boolean includeStops) {
    	if(timer != null) {
    		timer.stop();
    	}
    	mapViewer.removeAllMapMarkers();
    	mapViewer.removeAllMapPolygons();
    	
    	final List<TripPoint> trip;
    	if(includeStops) {
    		trip = TripPoint.getTrip();
    	} else {
    		trip = TripPoint.getMovingTrip();
    	}
    	if(trip.size() < 2) {
    		return;
    	}
    	final long totalMs = seconds * 1000L;
    	final long startTime = System.currentTimeMillis();
    	final int[] lastDrawn = {0};
    	
    	raccoon = new IconMarker(toCoord(trip.get(0)), raccoonImage);
    	mapViewer.addMapMarker(raccoon);
    	
    	timer = new Timer(FRAME_DELAY, null);
    	timer.addActionListener(new ActionListener() {
    		@Override
    		public void actionPerformed(ActionEvent e) {
    			long timePassed = System.currentTimeMillis() - startTime;
    			double fraction = Math.min(1.0, (double) timePassed/totalMs);
    			int target = (int) Math.round(fraction * (trip.size() - 1));
    			
    			for(int i = lastDrawn[0] + 1; i <= target; i++) {
    				Coordinate a = toCoord(trip.get(i-1));
    				Coordinate b = toCoord(trip.get(i));
    				MapPolygonImpl line = new MapPolygonImpl(a,b,b);
    				line.setColor(Color.RED);
    				mapViewer.addMapPolygon(line);
    			}
    			if(target != lastDrawn[0]) {
    				mapViewer.removeMapMarker(raccoon);
    				raccoon = new IconMarker(toCoord(trip.get(target)), raccoonImage);
    				mapViewer.addMapMarker(raccoon);
    				lastDrawn[0] = target;
    			}
    			if(fraction >= 1.0) {
    				timer.stop();
    			}
    		}
    	});
    	timer.start();
    }
}
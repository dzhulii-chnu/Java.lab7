import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import javax.swing.*;

public class Main {
    private static final int WIDTH = 720;
    private static final int HEIGHT = 480;
    private static final int RADIUS = 6;
    private static final double V = 110.0; // пікселів за секунду
    private static final int FRAME_MS = 16;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(Main::showWindow);
    }

    private static void showWindow() {
        Group legal = new Group(0, 0, new Color(32, 88, 172));
        Group individual = new Group(WIDTH / 2, HEIGHT / 2, new Color(13, 115, 93));

        JPanel simulation = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                legal.drawZone(g, "Юридичні особи");
                individual.drawZone(g, "Фізичні особи");
                g.setColor(new Color(205, 210, 218));
                g.drawLine(WIDTH / 2, 0, WIDTH / 2, HEIGHT);
                g.drawLine(0, HEIGHT / 2, WIDTH, HEIGHT / 2);
                legal.drawPeople(g);
                individual.drawPeople(g);
            }
        };
        simulation.setBackground(Color.WHITE);
        simulation.setPreferredSize(new Dimension(WIDTH, HEIGHT));

        JButton addLegal = new JButton("Додати юридичну особу");
        addLegal.addActionListener(event -> {
            legal.addPerson();
            simulation.repaint();
        });
        JButton addIndividual = new JButton("Додати фізичну особу");
        addIndividual.addActionListener(event -> {
            individual.addPerson();
            simulation.repaint();
        });
        JPanel controls = new JPanel();
        controls.add(addLegal);
        controls.add(addIndividual);

        Thread legalThread = new Thread(() -> animate(legal, simulation), "legal-persons");
        Thread individualThread = new Thread(() -> animate(individual, simulation), "individuals");

        JFrame frame = new JFrame("Лабораторна №7 · Завдання 1 · Варіант 10");
        frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        frame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent event) {
                legalThread.interrupt();
                individualThread.interrupt();
            }
        });
        frame.add(simulation, BorderLayout.CENTER);
        frame.add(controls, BorderLayout.SOUTH);
        frame.setResizable(false);
        frame.pack();
        frame.setLocationRelativeTo(null);

        for (int i = 0; i < 4; i++) {
            legal.addPerson();
            individual.addPerson();
        }
        frame.setVisible(true);
        legalThread.start();
        individualThread.start();
    }

    private static void animate(Group group, JPanel simulation) {
        long previous = System.nanoTime();
        try {
            while (!Thread.currentThread().isInterrupted()) {
                Thread.sleep(FRAME_MS);
                long now = System.nanoTime();
                double step = V * (now - previous) / 1_000_000_000.0;
                previous = now;
                if (group.movePeople(step)) {
                    simulation.repaint();
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static final class Group {
        private final int zoneX;
        private final int zoneY;
        private final Color color;
        private final List<Person> people = new ArrayList<>();

        Group(int zoneX, int zoneY, Color color) {
            this.zoneX = zoneX;
            this.zoneY = zoneY;
            this.color = color;
        }

        synchronized void addPerson() {
            ThreadLocalRandom random = ThreadLocalRandom.current();
            double x = random.nextDouble(RADIUS, WIDTH - RADIUS);
            double y = random.nextDouble(RADIUS, HEIGHT - RADIUS);
            boolean inZone = x >= zoneX && x < zoneX + WIDTH / 2
                    && y >= zoneY && y < zoneY + HEIGHT / 2;

            if (inZone) {
                people.add(new Person(x, y, x, y));
                return;
            }

            double targetX = random.nextDouble(Math.max(RADIUS, zoneX),
                    Math.min(WIDTH - RADIUS, zoneX + WIDTH / 2));
            double targetY = random.nextDouble(Math.max(RADIUS, zoneY),
                    Math.min(HEIGHT - RADIUS, zoneY + HEIGHT / 2));
            people.add(new Person(x, y, targetX, targetY));
        }

        synchronized boolean movePeople(double step) {
            boolean moved = false;
            for (Person person : people) {
                if (person.move(step)) {
                    moved = true;
                }
            }
            return moved;
        }

        void drawZone(Graphics g, String label) {
            g.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 24));
            g.fillRect(zoneX, zoneY, WIDTH / 2, HEIGHT / 2);
            g.setColor(color);
            g.drawString(label, zoneX + 12, zoneY + 22);
        }

        synchronized void drawPeople(Graphics g) {
            g.setColor(color);
            for (Person person : people) {
                int x = (int) Math.round(person.x) - RADIUS;
                int y = (int) Math.round(person.y) - RADIUS;
                g.fillOval(x, y, 2 * RADIUS, 2 * RADIUS);
            }
        }
    }

    private static final class Person {
        private double x;
        private double y;
        private final double targetX;
        private final double targetY;

        Person(double x, double y, double targetX, double targetY) {
            this.x = x;
            this.y = y;
            this.targetX = targetX;
            this.targetY = targetY;
        }

        boolean move(double step) {
            double dx = targetX - x;
            double dy = targetY - y;
            double distance = Math.hypot(dx, dy);

            if (distance == 0.0) {
                return false;
            }

            if (distance <= step) {
                x = targetX;
                y = targetY;
            } else {
                double fraction = step / distance;
                x += dx * fraction;
                y += dy * fraction;
            }
            return true;
        }
    }
}
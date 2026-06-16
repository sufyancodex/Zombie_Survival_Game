public class Weapon {
    private String name;
    private int damage;
    private int currentAmmo;
    private int maxAmmo;
    private long fireDelay;
    private long lastFire = 0;
    public Weapon(String name, int damage, int currentAmmo, long fireDelay, long reloadTime, int maxAmmo) {
        this.name = name;
        this.damage = damage;
        this.currentAmmo = currentAmmo;
        this.maxAmmo = maxAmmo;
        this.fireDelay = fireDelay;
    }
    public boolean canShoot() { return System.currentTimeMillis() - lastFire >= fireDelay; }
    public void shoot() { lastFire = System.currentTimeMillis(); }
    public void addAmmo(int amount) { }
    public String getName() { return name; }
    public int getDamage() { return damage; }
    public int getCurrentAmmo() { return Integer.MAX_VALUE; }
    public int getMaxAmmo() { return Integer.MAX_VALUE; }
}
import { useEffect, useState } from "react";
import {
  Alert, AppBar, Avatar, Box, Button, Card, CardContent, Chip, Container,
  Dialog, DialogActions, DialogContent, DialogTitle, Divider, Drawer,
  Grid, IconButton, List, ListItemButton, ListItemIcon, ListItemText,
  MenuItem, Paper, Select, Snackbar, Stack, TextField,
  Toolbar, Typography,
} from "@mui/material";
import {
  Analytics, CalendarMonth, ContentCut, Dashboard, Logout, Notifications,
  Payment, Person, Reviews, Spa, Storefront, VerifiedUser,
} from "@mui/icons-material";
import { Navigate, Route, Routes, useNavigate } from "react-router-dom";
import { api } from "./api";
import { useAuth } from "./auth-context";

const nav = {
  CUSTOMER: [
    ["Discover", "discover", Storefront], ["My bookings", "bookings", CalendarMonth],
    ["Payments", "payments", Payment], ["AI advice", "advice", Spa],
  ],
  BEAUTICIAN: [
    ["Overview", "overview", Dashboard], ["Appointments", "appointments", CalendarMonth],
    ["My services", "services", ContentCut], ["Profile", "profile", Person],
  ],
  ADMIN: [
    ["Analytics", "analytics", Analytics], ["Users", "users", VerifiedUser],
    ["Salons", "salons", Storefront], ["Reviews", "reviews", Reviews],
  ],
};

function ErrorNotice({ error }) {
  return error ? <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert> : null;
}

function AuthPage({ mode }) {
  const auth = useAuth();
  const navigate = useNavigate();
  const [form, setForm] = useState({ name: "", email: "", password: "" });
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);
  const isRegister = mode === "register";

  async function submit(e) {
    e.preventDefault();
    setBusy(true);
    setError("");
    try {
      if (isRegister) {
        await auth.register(form.name, form.email, form.password);
        navigate("/login");
      } else {
        const role = await auth.login(form.email, form.password);
        navigate(role === "ADMIN" ? "/admin" : role === "BEAUTICIAN" ? "/beautician" : "/customer");
      }
    } catch (e) {
      setError(e.message);
    } finally {
      setBusy(false);
    }
  }

  return (
    <Box className="min-h-screen flex items-center justify-center p-6">
      <Paper elevation={8} className="w-full max-w-5xl overflow-hidden grid md:grid-cols-2">
        <Box className="hidden md:flex flex-col justify-between p-10 text-white"
          sx={{ background: "linear-gradient(145deg,#7c3aed,#ec4899)" }}>
          <Stack direction="row" spacing={1} sx={{ alignItems: "center" }}>
            <Spa /> <Typography variant="h5" sx={{ fontWeight: 800 }}>GlowBook</Typography>
          </Stack>
          <Box>
            <Typography variant="h3" sx={{ fontWeight: 900 }} gutterBottom>Beauty, booked beautifully.</Typography>
            <Typography color="rgba(255,255,255,.85)">Discover salons, choose a beautician, reserve a time, and manage every appointment in one place.</Typography>
          </Box>
          <Typography variant="caption">React · Material UI · Tailwind · Spring Boot</Typography>
        </Box>
        <Box className="p-8 md:p-12">
          <Typography variant="h4" sx={{ fontWeight: 800 }}>{isRegister ? "Create account" : "Welcome back"}</Typography>
          <Typography color="text.secondary" sx={{ mb: 3 }}>
            {isRegister ? "Start booking beauty services today." : "Sign in to your GlowBook workspace."}
          </Typography>
          <ErrorNotice error={error} />
          <Box component="form" onSubmit={submit}>
            <Stack spacing={2}>
              {isRegister && <TextField label="Full name" required value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} />}
              <TextField label="Email" type="email" required value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} />
              <TextField label="Password" type="password" required value={form.password} onChange={(e) => setForm({ ...form, password: e.target.value })} />
              <Button type="submit" variant="contained" size="large" disabled={busy}>
                {busy ? "Please wait…" : isRegister ? "Create account" : "Sign in"}
              </Button>
            </Stack>
          </Box>
          <Button onClick={() => navigate(isRegister ? "/login" : "/register")} sx={{ mt: 2 }}>
            {isRegister ? "Already have an account? Sign in" : "New here? Create account"}
          </Button>
        </Box>
      </Paper>
    </Box>
  );
}

function Protected({ role, children }) {
  const auth = useAuth();
  if (!auth.accessToken) return <Navigate to="/login" replace />;
  if (role && auth.role !== role) return <Navigate to={auth.role === "ADMIN" ? "/admin" : auth.role === "BEAUTICIAN" ? "/beautician" : "/customer"} replace />;
  return children;
}

function Shell({ role, title, children }) {
  const auth = useAuth();
  const navigate = useNavigate();
  const [tab, setTab] = useState(nav[role]?.[0]?.[1] || "");
  const items = nav[role] || [];
  return (
    <Box className="min-h-screen flex">
      <Drawer variant="permanent" sx={{ width: 245, "& .MuiDrawer-paper": { width: 245, border: 0, background: "#21162e", color: "white" } }}>
        <Toolbar>
          <Stack direction="row" spacing={1} sx={{ alignItems: "center" }}><Spa color="secondary" /><Typography variant="h6" sx={{ fontWeight: 900 }}>GlowBook</Typography></Stack>
        </Toolbar>
        <Box sx={{ px: 2, py: 3 }}>
          <Typography variant="caption" color="rgba(255,255,255,.55)">WORKSPACE</Typography>
          <List sx={{ mt: 1 }}>
            {items.map(([label, key, Icon]) => (
              <ListItemButton key={key} selected={tab === key} onClick={() => setTab(key)} sx={{ borderRadius: 3, mb: .5, "&.Mui-selected": { background: "rgba(139,92,246,.35)" } }}>
                <ListItemIcon sx={{ color: "inherit", minWidth: 38 }}><Icon /></ListItemIcon>
                <ListItemText primary={label} />
              </ListItemButton>
            ))}
          </List>
        </Box>
        <Box sx={{ mt: "auto", p: 2 }}>
          <Button fullWidth color="inherit" startIcon={<Logout />} onClick={async () => { await auth.logout(); navigate("/login"); }}>Sign out</Button>
        </Box>
      </Drawer>
      <Box sx={{ ml: "245px", width: "calc(100% - 245px)" }}>
        <AppBar position="sticky" elevation={0} color="transparent" sx={{ backdropFilter: "blur(12px)", borderBottom: "1px solid #eadff2" }}>
          <Toolbar>
            <Typography variant="h6" sx={{ fontWeight: 800, flexGrow: 1 }}>{title}</Typography>
            <IconButton><Notifications /></IconButton>
            <Avatar sx={{ ml: 1, bgcolor: "#8b5cf6" }}>{role[0]}</Avatar>
          </Toolbar>
        </AppBar>
        <Container maxWidth="xl" sx={{ py: 4 }}>{children(tab, setTab)}</Container>
      </Box>
    </Box>
  );
}

function CustomerPage() {
  const [salons, setSalons] = useState([]);
  const [services, setServices] = useState([]);
  const [staff, setStaff] = useState([]);
  const [bookings, setBookings] = useState([]);
  const [selectedSalon, setSelectedSalon] = useState("");
  const [selectedService, setSelectedService] = useState("");
  const [selectedStaff, setSelectedStaff] = useState("");
  const [startAt, setStartAt] = useState("");
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");
  const [dialog, setDialog] = useState(false);

  async function load() {
    try {
      const [s, b] = await Promise.all([
        api.get("/api/v1/salons/summaries"),
        api.get("/api/v1/bookings/me"),
      ]);
      setSalons(s.data.content || s.data || []);
      setBookings(b.data.content || b.data || []);
    } catch (e) { setError(e.message); }
  }
  useEffect(() => {
    let active = true;
    Promise.all([
      api.get("/api/v1/salons/summaries"),
      api.get("/api/v1/bookings/me"),
    ]).then(([s, b]) => {
      if (!active) return;
      setSalons(s.data.content || s.data || []);
      setBookings(b.data.content || b.data || []);
    }).catch((e) => {
      if (active) setError(e.message);
    });
    return () => { active = false; };
  }, []);

  async function chooseSalon(id) {
    setSelectedSalon(id); setSelectedService(""); setSelectedStaff("");
    try {
      const [sv, st] = await Promise.all([
        api.get(`/api/v1/salons/${id}/services`),
        api.get(`/api/v1/salons/${id}/staff`),
      ]);
      setServices(sv.data.content || sv.data || []);
      setStaff(st.data.content || st.data || []);
    } catch (e) { setError(e.message); }
  }

  async function book() {
    if (!selectedSalon || !selectedService || !selectedStaff || !startAt) return setError("Select salon, service, beautician and date.");
    try {
      await api.post("/api/v1/bookings", {
        salonId: selectedSalon, serviceId: selectedService,
        beauticianProfileId: selectedStaff, startAt: new Date(startAt).toISOString(),
        serviceLocation: "SALON", paymentMethod: "ONLINE",
      });
      setDialog(false); setNotice("Booking created successfully."); load();
    } catch (e) { setError(e.message); }
  }

  return (
    <Shell role="CUSTOMER" title="Customer workspace">
      {(tab) => <>
        <ErrorNotice error={error} />
        {tab === "discover" && <>
          <Stack direction={{ xs: "column", sm: "row" }} sx={{ justifyContent: "space-between", mb: 3 }}>
            <Box><Typography variant="h4" sx={{ fontWeight: 900 }}>Find your perfect salon</Typography><Typography color="text.secondary">Discover trusted beauty professionals near you.</Typography></Box>
            <Button variant="contained" startIcon={<CalendarMonth />} onClick={() => setDialog(true)}>Book appointment</Button>
          </Stack>
          <Grid container spacing={3}>
            {salons.map((s) => <Grid key={s.id} size={{ xs: 12, sm: 6, md: 4 }}>
              <Card elevation={0} sx={{ border: "1px solid #eadff2", height: "100%" }}>
                <CardContent>
                  <Stack direction="row" spacing={2}><Avatar sx={{ bgcolor: "#f3e8ff", color: "#7c3aed" }}><Storefront /></Avatar><Box><Typography sx={{ fontWeight: 800 }}>{s.name}</Typography><Typography variant="caption" color="text.secondary">{s.address}</Typography></Box></Stack>
                  <Typography sx={{ my: 2 }} color="text.secondary">{s.description}</Typography>
                  <Stack direction="row" spacing={1}><Chip label={`★ ${s.averageRating || 0}`} /><Chip label={`${s.staffCount || 0} staff`} /><Chip label={`${s.currency || "INR"} ${s.minPrice || 0}+`} /></Stack>
                  <Button fullWidth sx={{ mt: 2 }} onClick={() => { chooseSalon(s.id); setDialog(true); }}>View & book</Button>
                </CardContent>
              </Card>
            </Grid>)}
          </Grid>
        </>}
        {tab === "bookings" && <BookingList bookings={bookings} />}
        {tab === "payments" && <InfoCard title="Payments" text="Create a Razorpay order from a booking, complete verification, and view invoices through the payment API." />}
        {tab === "advice" && <Advice />}
        <Dialog open={dialog} onClose={() => setDialog(false)} fullWidth maxWidth="sm">
          <DialogTitle sx={{ fontWeight: 800 }}>Create appointment</DialogTitle>
          <DialogContent><Stack spacing={2} sx={{ mt: 1 }}>
            <Select value={selectedSalon} displayEmpty onChange={(e) => chooseSalon(e.target.value)}>
              <MenuItem value="" disabled>Select salon</MenuItem>{salons.map((s) => <MenuItem key={s.id} value={s.id}>{s.name}</MenuItem>)}
            </Select>
            <Select value={selectedService} displayEmpty onChange={(e) => setSelectedService(e.target.value)}>
              <MenuItem value="" disabled>Select service</MenuItem>{services.map((s) => <MenuItem key={s.id} value={s.id}>{s.name} · {s.currency} {s.price}</MenuItem>)}
            </Select>
            <Select value={selectedStaff} displayEmpty onChange={(e) => setSelectedStaff(e.target.value)}>
              <MenuItem value="" disabled>Select beautician</MenuItem>{staff.map((s) => <MenuItem key={s.id} value={s.id}>{s.displayName || s.id}</MenuItem>)}
            </Select>
            <TextField label="Start date & time" type="datetime-local" value={startAt} onChange={(e) => setStartAt(e.target.value)} slotProps={{ inputLabel: { shrink: true } }} />
          </Stack></DialogContent>
          <DialogActions><Button onClick={() => setDialog(false)}>Cancel</Button><Button variant="contained" onClick={book}>Create booking</Button></DialogActions>
        </Dialog>
        <Snackbar open={!!notice} autoHideDuration={4000} onClose={() => setNotice("")} message={notice} />
      </>}
    </Shell>
  );
}

function BookingList({ bookings }) {
  return <Grid container spacing={2}>{bookings.map((b) => <Grid key={b.bookingId} size={{ xs: 12, md: 6 }}>
    <Card elevation={0} sx={{ border: "1px solid #eadff2" }}><CardContent>
      <Stack direction="row" sx={{ justifyContent: "space-between" }}><Typography sx={{ fontWeight: 800 }}>Booking {b.bookingId?.slice(0, 8)}</Typography><Chip label={b.status} color={b.status === "CONFIRMED" ? "success" : "default"} /></Stack>
      <Typography color="text.secondary" sx={{ mt: 1 }}>{new Date(b.startAt).toLocaleString()}</Typography>
      <Typography>{b.currency} {b.price}</Typography>
    </CardContent></Card>
  </Grid>)}</Grid>;
}

function Advice() {
  const [prompt, setPrompt] = useState("");
  const [answer, setAnswer] = useState("");
  const [error, setError] = useState("");
  async function ask() {
    try { const { data } = await api.post("/api/v1/ai/beauty-advice", { message: prompt }); setAnswer(data.answer || data.message || JSON.stringify(data)); }
    catch (e) { setError(e.message); }
  }
  return <Paper sx={{ p: 3 }}><Typography variant="h5" sx={{ fontWeight: 800 }}>AI beauty advice</Typography><ErrorNotice error={error} />
    <TextField fullWidth multiline rows={4} label="What would you like advice about?" value={prompt} onChange={(e) => setPrompt(e.target.value)} sx={{ my: 2 }} />
    <Button variant="contained" onClick={ask}>Ask GlowBook AI</Button>{answer && <Alert severity="success" sx={{ mt: 2 }}>{answer}</Alert>}
  </Paper>;
}

function BeauticianPage() {
  const [profiles, setProfiles] = useState([]);
  const [appointments, setAppointments] = useState([]);
  const [error, setError] = useState("");
  useEffect(() => {
    Promise.all([api.get("/api/v1/users/me/staff-profiles"), api.get("/api/v1/users/me/appointments")])
      .then(([p, a]) => { setProfiles(p.data || []); setAppointments(a.data || []); })
      .catch((e) => setError(e.message));
  }, []);
  return <Shell role="BEAUTICIAN" title="Beautician workspace">{(tab) => <>
    <ErrorNotice error={error} />
    {tab === "overview" && <Grid container spacing={3}>
      <Grid size={{ xs: 12, md: 4 }}><Stat title="Appointments" value={appointments.length} icon={<CalendarMonth />} /></Grid>
      <Grid size={{ xs: 12, md: 4 }}><Stat title="Profiles" value={profiles.length} icon={<Person />} /></Grid>
      <Grid size={{ xs: 12, md: 4 }}><Stat title="Services" value="Manage" icon={<ContentCut />} /></Grid>
    </Grid>}
    {tab === "appointments" && <BookingList bookings={appointments} />}
    {tab === "services" && <InfoCard title="My services" text="Manage your service catalogue and availability through the staff and schedule APIs." />}
    {tab === "profile" && <InfoCard title="My profile" text="Update professional details, specialties, and salon associations through the staff profile API." />}
  </>}</Shell>;
}

function AdminPage() {
  const [overview, setOverview] = useState({});
  const [users, setUsers] = useState([]);
  const [error, setError] = useState("");
  useEffect(() => {
    Promise.all([api.get("/api/v1/admin/analytics/overview"), api.get("/api/v1/admin/users")])
      .then(([o, u]) => { setOverview(o.data || {}); setUsers(u.data.content || u.data || []); })
      .catch((e) => setError(e.message));
  }, []);
  return <Shell role="ADMIN" title="Admin control center">{(tab) => <>
    <ErrorNotice error={error} />
    {tab === "analytics" && <Grid container spacing={3}>
      {Object.entries(overview).slice(0, 8).map(([k, v]) => <Grid key={k} size={{ xs: 12, sm: 6, md: 3 }}><Stat title={k.replaceAll("_", " ")} value={String(v)} icon={<Analytics />} /></Grid>)}
    </Grid>}
    {tab === "users" && <Paper><List>{users.map((u) => <ListItemButton key={u.id || u.userId}>
      <Avatar sx={{ mr: 2 }}>{(u.name || u.email || "U")[0]}</Avatar><ListItemText primary={u.name || u.email} secondary={`${u.role || "USER"} · ${u.status || "ACTIVE"}`} />
    </ListItemButton>)}</List></Paper>}
    {tab === "salons" && <InfoCard title="Salon management" text="Create, update, activate, and review salons through the salon management API." />}
    {tab === "reviews" && <InfoCard title="Review moderation" text="Review customer feedback and control review visibility through the review moderation API." />}
  </>}</Shell>;
}

function Stat({ title, value, icon }) {
  return <Card elevation={0} sx={{ border: "1px solid #eadff2" }}><CardContent><Stack direction="row" sx={{ justifyContent: "space-between" }}><Box><Typography color="text.secondary" sx={{ textTransform: "capitalize" }}>{title}</Typography><Typography variant="h4" sx={{ fontWeight: 900 }}>{value}</Typography></Box><Avatar sx={{ bgcolor: "#f3e8ff", color: "#7c3aed" }}>{icon}</Avatar></Stack></CardContent></Card>;
}

function InfoCard({ title, text }) {
  return <Paper sx={{ p: 4 }}><Typography variant="h5" sx={{ fontWeight: 800 }}>{title}</Typography><Divider sx={{ my: 2 }} /><Typography color="text.secondary">{text}</Typography></Paper>;
}

export default function App() {
  const auth = useAuth();
  return (
    <Routes>
      <Route path="/" element={<Navigate to={auth.accessToken ? (auth.role === "ADMIN" ? "/admin" : auth.role === "BEAUTICIAN" ? "/beautician" : "/customer") : "/login"} replace />} />
      <Route path="/login" element={<AuthPage mode="login" />} />
      <Route path="/register" element={<AuthPage mode="register" />} />
      <Route path="/customer" element={<Protected role="CUSTOMER"><CustomerPage /></Protected>} />
      <Route path="/beautician" element={<Protected role="BEAUTICIAN"><BeauticianPage /></Protected>} />
      <Route path="/admin" element={<Protected role="ADMIN"><AdminPage /></Protected>} />
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}

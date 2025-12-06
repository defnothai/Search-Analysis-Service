import { Route, Routes } from "react-router-dom";
import Search from "./Components/Search.jsx";
import LoginPage from "./Components/LoginPage.jsx";
import AdminPage from "./Components/AdminPage.jsx";
import RegisterPage from "./Components/RegisterPage.jsx";

function App() {
  return (
    <Routes>
      <Route path="/" element={<Search />} />
      <Route path="/login" element={<LoginPage />} />
      <Route path="/search" element={<Search />} />
      <Route path="/admin" element={<AdminPage />} />
      <Route path="/register" element={<RegisterPage />} />
    </Routes>
  );
}

export default App;

import React from "react";
import { useNavigate } from "react-router-dom";
import "./Header.css";
import { API_BASE_URL } from "../../config";

const Header = () => {
  const navigate = useNavigate();
  const username = localStorage.getItem("username");
  const isLoggedIn = !!username;

  const handleLogout = async () => {
    try {
      const response = await fetch(`${API_BASE_URL}/api/auth/logout`, {
        method: "POST",
        credentials: "include", // để gửi cookie nếu có
      });

      const data = await response.json();

      if (response.ok && data.success) {
        // Xóa thông tin đăng nhập
        localStorage.removeItem("username");
        localStorage.removeItem("token");
        localStorage.removeItem("isLoggedIn");
        localStorage.removeItem("role");

        alert("✅ Đăng xuất thành công!");
        navigate("/");
      } else {
        alert(
          "⚠️ Đăng xuất thất bại: " + (data.message || "Lỗi không xác định")
        );
      }
    } catch (error) {
      console.error("Lỗi khi đăng xuất:", error);
      alert("🚫 Không thể kết nối đến máy chủ.");
    }
  };

  return (
    <header className="header">
      <div className="header-left">Trang tìm kiếm</div>
      <div className="header-center"></div>
      <div className="header-right">
        {isLoggedIn ? (
          <>
            <span className="welcome-text">Xin chào, {username}</span>
            <button className="logout-button" onClick={handleLogout}>
              Đăng xuất
            </button>
          </>
        ) : (
          <button className="login-button" onClick={() => navigate("/login")}>
            Đăng nhập
          </button>
        )}
      </div>
    </header>
  );
};

export default Header;

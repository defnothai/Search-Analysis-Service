import React, { useState } from "react";
import "./LoginPage-clean.css";
import { useNavigate } from "react-router-dom";
import { API_BASE_URL } from "../../config";

const LoginPage = () => {
  const [username, setUsername] = useState("");
  const [password, setPassword] = useState("");
  const navigate = useNavigate();

  const handleLogin = async (e) => {
    e.preventDefault();

    try {
      const response = await fetch(`${API_BASE_URL}/api/auth/login`, {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
        },
        body: JSON.stringify({ username, password }),
        credentials: "include", // để nhận cookie từ backend
      });

      const data = await response.json();

      if (response.ok) {
        alert("🎉 Đăng nhập thành công!");
        if (data.data?.username) {
          localStorage.setItem("username", data.data.username);
        }

        if (data.data?.role === "ADMIN") {
          navigate("/admin");
        } else {
          navigate("/search");
        }
      } else {
        const message = data.message || "Đăng nhập thất bại.";
        alert("❌ " + message);
      }
    } catch (error) {
      console.error("Lỗi khi gửi yêu cầu:", error);
      alert("🚫 Không thể kết nối đến máy chủ.");
    }
  };

  return (
    <div className="login-container">
      <div className="login-form">
        <a href="/" className="back-link">
          &#8592; Quay về Trang chủ
        </a>
        <h2 className="login-title">Đăng nhập</h2>

        <form onSubmit={handleLogin}>
          <div className="form-group">
            <label className="form-label">Tên đăng nhập</label>
            <input
              type="text"
              value={username}
              onChange={(e) => setUsername(e.target.value)}
              placeholder="Nhập tên đăng nhập"
              required
              className="form-input"
            />
          </div>

          <div className="form-group">
            <label className="form-label">Mật khẩu</label>
            <input
              type="password"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              placeholder="Nhập mật khẩu"
              required
              className="form-input"
            />
          </div>

          <button type="submit" className="submit-btn">
            Đăng nhập
          </button>
        </form>

        <div className="form-links">
          <p>Chưa có tài khoản?</p>
          <a href="/register" className="form-link">
            ĐĂNG KÝ NGAY
          </a>
        </div>
      </div>
    </div>
  );
};

export default LoginPage;

import React, { useState } from "react";
import "./RegistPage-clean.css";
import { API_BASE_URL } from "../../config";
import { useNavigate } from "react-router-dom";

const RegisterPage = () => {
  const [username, setUsername] = useState("");
  const [password, setPassword] = useState("");
  const [email, setEmail] = useState("");
  const navigate = useNavigate();

  const handleRegister = async (e) => {
    e.preventDefault();

    try {
      const response = await fetch(`${API_BASE_URL}/api/auth/register`, {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
        },
        body: JSON.stringify({ username, password, email }),
      });

      const data = await response.json();

      if (response.ok && data.success) {
        alert("🎉 Đăng ký thành công!");
        navigate("/login");
      } else {
        const message =
          data.error?.message || "Đăng ký thất bại. Vui lòng thử lại.";
        alert("❌ " + message);
      }
    } catch (error) {
      console.error("Lỗi khi gửi yêu cầu:", error);
      alert("🚫 Không thể kết nối đến máy chủ.");
    }
  };

  return (
    <div className="register-page">
      {/* Floating particles background */}

      {/* Professional Alert Component */}
      {alert.show && (
        <div
          className={`fixed top-4 right-4 z-50 w-80 sm:w-96 max-w-[calc(100vw-2rem)] transform transition-all duration-500 ease-in-out ${
            alert.show
              ? "translate-x-0 opacity-100 scale-100"
              : "translate-x-full opacity-0 scale-95"
          }`}
        >
          <div
            className={`rounded-xl shadow-2xl backdrop-blur-sm border border-white/20 overflow-hidden ${
              alert.type === "success"
                ? "bg-gradient-to-r from-green-500 to-green-600 text-white"
                : "bg-gradient-to-r from-red-500 to-red-600 text-white"
            }`}
          >
            {/* Progress Bar */}
            <div className="h-1 bg-white/20 relative overflow-hidden">
              <div
                className="h-full bg-white transition-all ease-linear"
                style={{
                  width: `${alert.progress}%`,
                  transition: "width 0.1s linear",
                }}
              />
            </div>

            {/* Alert Content */}
            <div className="p-4">
              <div className="flex items-start space-x-3">
                {/* Icon */}
                <div
                  className={`flex-shrink-0 w-8 h-8 rounded-full flex items-center justify-center mt-0.5 ${
                    alert.type === "success" ? "bg-white/20" : "bg-white/20"
                  }`}
                >
                  {alert.type === "success" ? (
                    <svg
                      className="w-5 h-5 text-white"
                      fill="none"
                      stroke="currentColor"
                      viewBox="0 0 24 24"
                    >
                      <path
                        strokeLinecap="round"
                        strokeLinejoin="round"
                        strokeWidth="2"
                        d="M5 13l4 4L19 7"
                      />
                    </svg>
                  ) : (
                    <svg
                      className="w-5 h-5 text-white"
                      fill="none"
                      stroke="currentColor"
                      viewBox="0 0 24 24"
                    >
                      <path
                        strokeLinecap="round"
                        strokeLinejoin="round"
                        strokeWidth="2"
                        d="M6 18L18 6M6 6l12 12"
                      />
                    </svg>
                  )}
                </div>

                {/* Message and Timer */}
                <div className="flex-1 min-w-0 pr-2">
                  <p className="text-sm font-medium text-white leading-relaxed break-words">
                    {alert.message}
                  </p>
                  {alert.timeLeft > 0 && (
                    <p className="text-xs text-white/80 mt-1">
                      Tự động đóng trong {alert.timeLeft}s
                    </p>
                  )}
                </div>

                {/* Close Button */}
                <button
                  onClick={hideAlert}
                  className="flex-shrink-0 w-6 h-6 rounded-full bg-white/20 hover:bg-white/30 transition-colors duration-200 flex items-center justify-center group mt-0.5"
                >
                  <svg
                    className="w-4 h-4 text-white group-hover:scale-110 transition-transform duration-200"
                    fill="none"
                    stroke="currentColor"
                    viewBox="0 0 24 24"
                  >
                    <path
                      strokeLinecap="round"
                      strokeLinejoin="round"
                      strokeWidth="2"
                      d="M6 18L18 6M6 6l12 12"
                    />
                  </svg>
                </button>
              </div>
            </div>
          </div>
        </div>
      )}

      <div className="register-container">
        <h2 className="register-title">Đăng ký</h2>
        <p className="register-subtitle">Tạo tài khoản mới để bắt đầu</p>

        <form onSubmit={handleRegister} className="register-form">
          <div className="form-group">
            <label className="form-label">Email</label>
            <input
              type="email"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              placeholder="Nhập email"
              required
              className="form-input"
            />
          </div>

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
            Đăng ký
          </button>
        </form>

        <div className="form-links">
          <p>Đã có tài khoản?</p>
          <a href="/login" className="form-link">
            ĐĂNG NHẬP NGAY
          </a>
        </div>
      </div>
    </div>
  );
};

export default RegisterPage;

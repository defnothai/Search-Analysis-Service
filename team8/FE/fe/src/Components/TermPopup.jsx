import React, { useState, useEffect } from "react";
import axios from "axios";
import "./TermPopup.css";

function TermPopup({ onClose }) {
  const [activeTab, setActiveTab] = useState("top");
  const [topTerms, setTopTerms] = useState([]);
  const [trendingTerms, setTrendingTerms] = useState([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState(null);
  const [zeroTerms, setZeroTerms] = useState([]);
  const getLocalDateTime = () => {
    const now = new Date();
    const offset = now.getTimezoneOffset(); // phút lệch so với UTC
    const localDate = new Date(now.getTime() - offset * 60000);
    return localDate.toISOString().slice(0, 16); // yyyy-MM-ddTHH:mm
  };

  const [fromDate, setFromDate] = useState(getLocalDateTime);
  const [toDate, setToDate] = useState(getLocalDateTime);

  useEffect(() => {
    if (activeTab === "top") fetchTopTerms();
  }, [activeTab]);

  useEffect(() => {
    if (activeTab === "zero") fetchZeroTerms();
  }, [activeTab]);

  useEffect(() => {
    if (activeTab === "trending") fetchTrendingTerms();
  }, [activeTab]);
  const fetchZeroTerms = async () => {
    setLoading(true);
    setError(null);
    try {
      const token = localStorage.getItem("token");

      const response = await axios.get(
        "http://localhost:8080/api/analytics/search/zero-terms",
        {
          params: {
            from: new Date(fromDate).toISOString(),
            to: new Date(toDate).toISOString(),
            size: 5,
          },
          headers: {
            Authorization: `Bearer ${token}`,
          },
          withCredentials: true,
        }
      );

      if (Array.isArray(response.data)) {
        setZeroTerms(response.data);
      } else {
        setZeroTerms([]);
        setError("Dữ liệu zero-term không hợp lệ.");
      }
    } catch (err) {
      if (err.response) {
        setError(`Lỗi ${err.response.status}: ${err.response.data}`);
      } else {
        setError(`Lỗi kết nối: ${err.message}`);
      }
      setZeroTerms([]);
    } finally {
      setLoading(false);
    }
  };

  const fetchTrendingTerms = async () => {
    setLoading(true);
    setError(null);
    try {
      const token = localStorage.getItem("token");

      const response = await axios.get(
        "http://localhost:8080/api/analytics/search/trending",
        {
          params: {
            from: new Date(fromDate).toISOString(),
            to: new Date(toDate).toISOString(),
            size: 5,
          },
          headers: {
            Authorization: `Bearer ${token}`,
          },
          withCredentials: true,
        }
      );

      if (Array.isArray(response.data)) {
        setTrendingTerms(response.data);
      } else {
        setTrendingTerms([]);
        setError("Dữ liệu trending không hợp lệ.");
      }
    } catch (err) {
      if (err.response) {
        setError(`Lỗi ${err.response.status}: ${err.response.data}`);
      } else {
        setError(`Lỗi kết nối: ${err.message}`);
      }
      setTrendingTerms([]);
    } finally {
      setLoading(false);
    }
  };
  const fetchTopTerms = async () => {
    setLoading(true);
    setError(null);
    try {
      const token = localStorage.getItem("token");

      const response = await axios.get(
        "http://localhost:8080/api/analytics/search/top-terms",
        {
          params: {
            from: new Date(fromDate).toISOString(),
            to: new Date(toDate).toISOString(),
            size: 5,
          },
          headers: {
            Authorization: `Bearer ${token}`,
          },
          withCredentials: true,
        }
      );

      if (Array.isArray(response.data)) {
        setTopTerms(response.data);
      } else {
        setTopTerms([]);
        setError("Dữ liệu trả về không hợp lệ.");
      }
    } catch (err) {
      if (err.response) {
        setError(`Lỗi ${err.response.status}: ${err.response.data}`);
      } else {
        setError(`Lỗi kết nối: ${err.message}`);
      }
      setTopTerms([]);
    } finally {
      setLoading(false);
    }
  };

  const renderContent = () => {
    if (activeTab === "top") {
      if (loading) return <p>⏳ Đang tải dữ liệu...</p>;
      if (error) return <p className="error-text">❌ {error}</p>;
      if (topTerms.length === 0) return <p>Không có dữ liệu từ khóa.</p>;

      return (
        <ul className="term-list">
          {topTerms.map((item, index) => (
            <li key={index}>
              {index === 0
                ? "🥇"
                : index === 1
                ? "🥈"
                : index === 2
                ? "🥉"
                : "🔹"}{" "}
              <strong>{item.term}</strong> —{" "}
              <span>{item.count} lượt tìm kiếm</span>
            </li>
          ))}
        </ul>
      );
    }

    if (activeTab === "trending") {
      if (loading) return <p>⏳ Đang tải dữ liệu...</p>;
      if (error) return <p className="error-text">❌ {error}</p>;
      if (trendingTerms.length === 0) return <p>Không có dữ liệu trending.</p>;

      return (
        <ul className="term-list">
          {trendingTerms.map((item, index) => (
            <li key={index}>
              🔥 <strong>{item.term}</strong> —{" "}
              <span>{item.count} lượt tăng</span>
            </li>
          ))}
        </ul>
      );
    }

    if (activeTab === "zero") {
      if (loading) return <p>⏳ Đang tải dữ liệu...</p>;
      if (error) return <p className="error-text">❌ {error}</p>;
      if (zeroTerms.length === 0)
        return <p>Không có từ khóa nào không có kết quả.</p>;

      return (
        <ul className="term-list">
          {zeroTerms.map((item, index) => (
            <li key={index}>
              🚫 <strong>{item.term}</strong> —{" "}
              <span>{item.count} lượt tìm không có kết quả</span>
            </li>
          ))}
        </ul>
      );
    }

    return null;
  };

  return (
    <div className="popup-overlay">
      <div className="popup-content">
        <h2 className="popup-title">📊 Thống kê từ khóa</h2>
        <div className="date-inputs">
          <label>
            Từ ngày:
            <input
              type="datetime-local"
              value={fromDate}
              onChange={(e) => setFromDate(e.target.value)}
            />
          </label>
          <label>
            Đến ngày:
            <input
              type="datetime-local"
              value={toDate}
              onChange={(e) => setToDate(e.target.value)}
            />
          </label>
        </div>

        <div className="tab-buttons">
          <button
            onClick={() => setActiveTab("top")}
            className={activeTab === "top" ? "active" : ""}
          >
            Top Term
          </button>
          <button
            onClick={() => setActiveTab("trending")}
            className={activeTab === "trending" ? "active" : ""}
          >
            Trending
          </button>
          <button
            onClick={() => setActiveTab("zero")}
            className={activeTab === "zero" ? "active" : ""}
          >
            Zero Term
          </button>
        </div>
        <div className="tab-content">{renderContent()}</div>
        <button onClick={onClose} className="close-btn">
          Đóng
        </button>
      </div>
    </div>
  );
}

export default TermPopup;

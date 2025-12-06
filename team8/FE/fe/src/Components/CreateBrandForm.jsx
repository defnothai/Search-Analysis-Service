import React, { useState, useEffect } from "react";
import "./CreateBrandForm.css";
import { useNavigate } from "react-router-dom";

const CreateBrandForm = ({ onClose }) => {
    const [formData, setFormData] = useState({
        name: "",
        country: ""
    });
    const navigate = useNavigate();





    const handleChange = (e) => {
        const { name, value } = e.target;
        setFormData((prev) => ({ ...prev, [name]: value }));
    };

    const handleSubmit = async (e) => {
        e.preventDefault();

        try {
            const response = await fetch("http://localhost:8080/api/brands", {
                method: "POST",
                headers: {
                    "Content-Type": "application/json",
                },
                credentials: "include",
                body: JSON.stringify(formData),
            });

            if (!response.ok) throw new Error("Tạo sản phẩm thất bại");

            const result = await response.json();
            console.log("Tạo thành công:", result);
            alert("✅ Tạo sản phẩm thành công!");
            navigate("/admin");
            setTimeout(() => {
                onClose();
            }, 100);
        } catch (error) {
            console.error("Lỗi khi tạo sản phẩm:", error);
            alert("🚫 Không thể tạo sản phẩm. Vui lòng thử lại.");
        }
    };

    return (
        <div className="popup-overlay">
            <div className="popup-form">
                <h2 className="mb-4 text-xl font-bold">Tạo brand mới</h2>
                <form onSubmit={handleSubmit} className="form-fields">
                    <input
                        name="name"
                        placeholder="Tên thương hiệu"
                        value={formData.name}
                        onChange={handleChange}
                        required
                    />
                    <input
                        name="country"
                        placeholder="Nguồn gốc"
                        value={formData.country}
                        onChange={handleChange}
                        required
                    />

                    <div className="form-actions">
                        <button type="submit">Tạo</button>
                        <button type="button" onClick={onClose}>Hủy</button>
                    </div>
                </form>
            </div>
        </div>
    );
};

export default CreateBrandForm;
